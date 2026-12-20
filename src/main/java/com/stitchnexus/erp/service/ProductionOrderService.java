package com.stitchnexus.erp.service;

import com.stitchnexus.erp.storage.DataRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class ProductionOrderService {

    private static final List<String> STAGES_19 = List.of(
        "Customer Order Confirmation", "Product Design and Specification", "Fabric Procurement",
        "Fabric Inspection", "Pattern Making", "Fabric Cutting", "Cutting Quality Inspection",
        "Component Bundling", "Stitching", "In-Process Quality Inspection", "Rework and Defect Correction",
        "Thread Trimming", "Ironing", "Final Quality Inspection", "Folding", "Labelling",
        "Packing", "Finished Goods Inventory", "Dispatch"
    );

    private final DataRepository repo;
    private final AuditLogService audit;

    public ProductionOrderService(DataRepository repo, AuditLogService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public Map<String, String> createOrderWithBatchesAndStages(Map<String, String> input, String actorRole, String actorUser) {
        Map<String, String> order = new LinkedHashMap<>(input);
        String orderId = order.getOrDefault("Production_Order_ID", "").isBlank()
                ? repo.nextId("Production_Orders", "PO-2026")
                : order.get("Production_Order_ID");
        order.put("Production_Order_ID", orderId);
        if (order.getOrDefault("Order_Date", "").isBlank()) order.put("Order_Date", LocalDate.now().toString());
        if (order.getOrDefault("Production_Status", "").isBlank()) order.put("Production_Status", "Confirmed");
        if (order.getOrDefault("Completed_Qty", "").isBlank()) order.put("Completed_Qty", "0");
        if (order.getOrDefault("Delay_Risk_Flag", "").isBlank()) order.put("Delay_Risk_Flag", "LOW");

        Map<String, String> savedOrder = repo.append("Production_Orders", order);

        // Auto-generate size-wise batches from Size_Breakdown (e.g., "S:100,M:200,L:300")
        String breakdown = savedOrder.getOrDefault("Size_Breakdown", "");
        List<String> createdBatches = new ArrayList<>();
        if (!breakdown.isBlank()) {
            for (String part : breakdown.split(",")) {
                String[] kv = part.trim().split(":");
                if (kv.length == 2) {
                    String sz = kv[0].trim();
                    String qty = kv[1].trim();
                    String batId = repo.nextId("Production_Batches", "BAT");
                    Map<String, String> b = new LinkedHashMap<>();
                    b.put("Batch_ID", batId);
                    b.put("Production_Order_ID", orderId);
                    b.put("Product_Code", savedOrder.getOrDefault("Product_Code", ""));
                    b.put("Product_Name", savedOrder.getOrDefault("Product_Name", ""));
                    b.put("Size", sz);
                    b.put("Colour", savedOrder.getOrDefault("Fabric_Colour", ""));
                    b.put("Batch_Qty", qty);
                    b.put("Completed_Qty", "0");
                    b.put("Rejected_Qty", "0");
                    b.put("Rework_Qty", "0");
                    b.put("Current_Stage", "Customer Order Confirmation");
                    b.put("Assigned_Department", "Production Management");
                    b.put("Batch_Status", "Planned");
                    b.put("Start_Date", savedOrder.getOrDefault("Production_Start_Date", LocalDate.now().toString()));
                    b.put("Target_Date", savedOrder.getOrDefault("Expected_Completion_Date", ""));
                    repo.append("Production_Batches", b);
                    createdBatches.add(batId);
                }
            }
        }
        String primaryBatch = createdBatches.isEmpty() ? repo.nextId("Production_Batches", "BAT") : createdBatches.get(0);
        for (int i = 0; i < STAGES_19.size(); i++) {
            Map<String, String> st = new LinkedHashMap<>();
            st.put("Stage_Record_ID", repo.nextId("Production_Stages", "STG"));
            st.put("Stage_Sequence", String.valueOf(i + 1));
            st.put("Stage_Name", STAGES_19.get(i));
            st.put("Production_Order_ID", orderId);
            st.put("Batch_ID", primaryBatch);
            st.put("Department", i < 5 ? "Production Management" : (i < 8 ? "Cutting Department" : (i < 11 ? "Stitching Department" : (i < 14 ? "Finishing Department" : "Packing Department"))));
            st.put("Planned_Qty", savedOrder.getOrDefault("Total_Order_Qty", "0"));
            st.put("Completed_Qty", i == 0 ? savedOrder.getOrDefault("Total_Order_Qty", "0") : "0");
            st.put("Rejected_Qty", "0");
            st.put("Rework_Qty", "0");
            st.put("Standard_Time_Mins", "120");
            st.put("Actual_Time_Mins", "0");
            st.put("Stage_Status", i == 0 ? "Completed" : "Pending");
            repo.append("Production_Stages", st);
        }

        audit.log(actorRole, actorUser, "PRODUCTION_ORDER", "CREATE", orderId,
                "Created order " + orderId + " with " + createdBatches.size() + " size batches and 19 workflow stages");
        return savedOrder;
    }

    public Map<String, String> recordFabricConsumption(Map<String, String> input, String actorRole, String actorUser) {
        Map<String, String> rec = new LinkedHashMap<>(input);
        if (rec.getOrDefault("Consumption_ID", "").isBlank()) {
            rec.put("Consumption_ID", repo.nextId("Fabric_Consumption", "CON"));
        }
        if (rec.getOrDefault("Date", "").isBlank()) rec.put("Date", LocalDate.now().toString());
        double issued = NumUtil.d(rec.get("Issued_Meters"));
        double consumed = NumUtil.d(rec.get("Consumed_Meters"));
        double wasted = NumUtil.d(rec.get("Wasted_Meters"));
        double garments = Math.max(1, NumUtil.d(rec.get("Garments_Produced")));

        double cpg = consumed / garments;
        double wastagePct = issued > 0 ? (wasted / issued) * 100.0 : 0.0;
        rec.put("Consumption_Per_Garment", NumUtil.fmt2(cpg));
        rec.put("Wastage_Pct", NumUtil.fmt2(wastagePct));
        rec.put("Variance_Flag", wastagePct > 5.0 ? "HIGH WASTAGE ALERT (>5%)" : "NORMAL");

        Map<String, String> saved = repo.append("Fabric_Consumption", rec);
        audit.log(actorRole, actorUser, "FABRIC", "CONSUMPTION", saved.get("Consumption_ID"),
                "Recorded fabric consumption; wastage=" + saved.get("Wastage_Pct") + "%");
        return saved;
    }

    public Map<String, String> recordQualityInspection(Map<String, String> input, String actorRole, String actorUser) {
        Map<String, String> rec = new LinkedHashMap<>(input);
        if (rec.getOrDefault("Inspection_ID", "").isBlank()) {
            rec.put("Inspection_ID", repo.nextId("Quality_Inspection", "QC"));
        }
        if (rec.getOrDefault("Inspection_Date", "").isBlank()) rec.put("Inspection_Date", LocalDate.now().toString());
        double insp = Math.max(1, NumUtil.d(rec.get("Inspected_Qty")));
        double acc = NumUtil.d(rec.get("Accepted_Qty"));
        double fpy = (acc / insp) * 100.0;
        rec.put("FPY_Pct", NumUtil.fmt1(fpy));
        if (rec.getOrDefault("Approval_Status", "").isBlank()) {
            rec.put("Approval_Status", fpy >= 94.0 ? "Approved" : "Hold - Rework Required");
        }
        Map<String, String> saved = repo.append("Quality_Inspection", rec);
        audit.log(actorRole, actorUser, "QUALITY", "INSPECTION", saved.get("Inspection_ID"),
                "QC FPY=" + saved.get("FPY_Pct") + "% (" + saved.get("Approval_Status") + ")");
        return saved;
    }
}
