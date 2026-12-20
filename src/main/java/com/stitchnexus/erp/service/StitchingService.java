package com.stitchnexus.erp.service;

import com.stitchnexus.erp.storage.DataRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class StitchingService {

    private final DataRepository repo;
    private final SettingsService settings;
    private final AuditLogService audit;

    public StitchingService(DataRepository repo, SettingsService settings, AuditLogService audit) {
        this.repo = repo;
        this.settings = settings;
        this.audit = audit;
    }

    public List<Map<String, String>> listStitchingRecords() {
        return repo.findAll("Stitching_Records");
    }

    public Map<String, String> recordStitching(Map<String, String> input, String actorRole, String actorUser) {
        Map<String, String> rec = new LinkedHashMap<>(input);
        if (rec.getOrDefault("Stitching_Record_ID", "").isBlank()) {
            rec.put("Stitching_Record_ID", repo.nextId("Stitching_Records", "STR"));
        }
        if (rec.getOrDefault("Date", "").isBlank()) {
            rec.put("Date", LocalDate.now().toString());
        }
        if (rec.getOrDefault("Department", "").isBlank()) {
            rec.put("Department", "Stitching Department");
        }

        // Resolve operation spec if available
        String prodType = rec.getOrDefault("Product_Type", "");
        String opName = rec.getOrDefault("Stitching_Operation", "");
        Optional<SettingsService.StitchingOpSpec> specOpt = settings.findOpSpec(prodType, opName);

        int stdCount = NumUtil.i(rec.get("Standard_Stitch_Count"));
        if (stdCount <= 0 && specOpt.isPresent()) {
            stdCount = specOpt.get().standardStitchCount();
            rec.put("Standard_Stitch_Count", String.valueOf(stdCount));
        }
        if (NumUtil.d(rec.get("Standard_Time_Per_Piece")) <= 0 && specOpt.isPresent()) {
            rec.put("Standard_Time_Per_Piece", NumUtil.fmt1(specOpt.get().standardMinutes()));
        }

        int actualCount = NumUtil.i(rec.get("Actual_Stitch_Count"));
        double thresholdPct = ((Number) settings.getConfig().getOrDefault("excessStitchThresholdPct", 10.0)).doubleValue();
        if (stdCount > 0 && actualCount > 0) {
            double excessPct = ((double) (actualCount - stdCount) / stdCount) * 100.0;
            rec.put("Excess_Stitch_Pct", NumUtil.fmt2(excessPct));
            boolean isExcess = excessPct > thresholdPct;
            if (specOpt.isPresent() && actualCount <= specOpt.get().maxPermittedStitch()) {
                isExcess = false; // Within approved seam specification tolerance
            }
            rec.put("Excess_Stitch_Flag", isExcess ? "EXCESS STITCH ALERT" : "NORMAL");
        } else {
            rec.put("Excess_Stitch_Pct", "");
            rec.put("Excess_Stitch_Flag", "NOT MEASURED");
        }

        Map<String, String> saved = repo.append("Stitching_Records", rec);

        // Also sync to Employee_Production for unified industrial engineering analytics
        double completed = Math.max(1, NumUtil.d(saved.get("Completed_Qty")));
        double accepted = NumUtil.d(saved.get("Accepted_Qty"));
        double stdMin = NumUtil.d(saved.get("Standard_Time_Per_Piece")) * completed;
        double actMin = Math.max(1, NumUtil.d(saved.get("Actual_Time_Per_Piece")) * completed);
        Map<String, String> ep = new LinkedHashMap<>();
        ep.put("Emp_Prod_ID", repo.nextId("Employee_Production", "EPR"));
        ep.put("Date", saved.get("Date"));
        ep.put("Employee_ID", saved.get("Employee_ID"));
        ep.put("Employee_Name", saved.get("Employee_Name"));
        ep.put("Department", saved.get("Department"));
        ep.put("Production_Order_ID", saved.get("Production_Order_ID"));
        ep.put("Batch_ID", saved.get("Batch_ID"));
        ep.put("Product_Name", saved.get("Product_Type"));
        ep.put("Operation", saved.get("Stitching_Operation"));
        ep.put("Assigned_Qty", saved.get("Assigned_Qty"));
        ep.put("Completed_Qty", saved.get("Completed_Qty"));
        ep.put("Accepted_Qty", saved.get("Accepted_Qty"));
        ep.put("Rejected_Qty", saved.get("Rejected_Qty"));
        ep.put("Rework_Qty", saved.get("Rework_Qty"));
        ep.put("Standard_Minutes", NumUtil.fmt1(stdMin));
        ep.put("Actual_Minutes", NumUtil.fmt1(actMin));
        ep.put("Efficiency_Pct", NumUtil.fmt1((stdMin / actMin) * 100.0));
        ep.put("Quality_Score", NumUtil.fmt1((accepted / completed) * 100.0));
        ep.put("Record_Source", saved.getOrDefault("Record_Source", "PRODUCTION"));
        repo.append("Employee_Production", ep);

        audit.log(actorRole, actorUser, "STITCHING", "CREATE", saved.get("Stitching_Record_ID"),
                "Recorded stitching for " + saved.get("Employee_ID") + " (" + saved.get("Excess_Stitch_Flag") + ")");
        return saved;
    }

    public List<Map<String, Object>> getEmployeePerformanceSummary() {
        List<Map<String, String>> records = repo.findAll("Stitching_Records");
        Map<String, List<Map<String, String>>> byEmp = new LinkedHashMap<>();
        for (Map<String, String> r : records) {
            byEmp.computeIfAbsent(r.getOrDefault("Employee_ID", "UNKNOWN"), k -> new ArrayList<>()).add(r);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (var entry : byEmp.entrySet()) {
            List<Map<String, String>> list = entry.getValue();
            int totalStitched = 0, accepted = 0, rejected = 0, rework = 0, excessIncidents = 0, fabricDamage = 0;
            double totalStdMins = 0, totalActMins = 0;
            String name = list.get(0).getOrDefault("Employee_Name", "");
            for (Map<String, String> r : list) {
                int comp = NumUtil.i(r.get("Completed_Qty"));
                totalStitched += comp;
                accepted += NumUtil.i(r.get("Accepted_Qty"));
                rejected += NumUtil.i(r.get("Rejected_Qty"));
                rework += NumUtil.i(r.get("Rework_Qty"));
                if (r.getOrDefault("Excess_Stitch_Flag", "").contains("EXCESS")) excessIncidents++;
                if (r.getOrDefault("Defect_Category", "").toLowerCase().contains("damage")) fabricDamage++;
                totalStdMins += NumUtil.d(r.get("Standard_Time_Per_Piece")) * comp;
                totalActMins += NumUtil.d(r.get("Actual_Time_Per_Piece")) * comp;
            }
            double qScore = totalStitched > 0 ? (accepted * 100.0 / totalStitched) : 0.0;
            double eff = totalActMins > 0 ? (totalStdMins * 100.0 / totalActMins) : 0.0;
            double avgTime = totalStitched > 0 ? (totalActMins / totalStitched) : 0.0;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("employeeId", entry.getKey());
            row.put("employeeName", name);
            row.put("totalStitched", totalStitched);
            row.put("accepted", accepted);
            row.put("rejected", rejected);
            row.put("rework", rework);
            row.put("excessStitchIncidents", excessIncidents);
            row.put("fabricDamageIncidents", fabricDamage);
            row.put("avgProductionTimeMins", Math.round(avgTime * 100.0) / 100.0);
            row.put("qualityScorePct", Math.round(qScore * 10.0) / 10.0);
            row.put("efficiencyPct", Math.round(eff * 10.0) / 10.0);
            out.add(row);
        }
        return out;
    }

    public Map<String, Object> calculateExcessStitchCheck(String productType, String operationName, int actualStitchCount) {
        Optional<SettingsService.StitchingOpSpec> specOpt = settings.findOpSpec(productType, operationName);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("productType", productType);
        res.put("operationName", operationName);
        res.put("actualStitchCount", actualStitchCount);
        if (specOpt.isEmpty()) {
            res.put("comparableStandardFound", false);
            res.put("status", "NO_BASELINE_SPEC");
            res.put("message", "No approved standard stitch specification configured for this operation.");
            return res;
        }
        SettingsService.StitchingOpSpec spec = specOpt.get();
        double excessPct = ((double) (actualStitchCount - spec.standardStitchCount()) / spec.standardStitchCount()) * 100.0;
        boolean flagged = actualStitchCount > spec.maxPermittedStitch();
        res.put("comparableStandardFound", true);
        res.put("standardStitchCount", spec.standardStitchCount());
        res.put("permittedRange", spec.minPermittedStitch() + " - " + spec.maxPermittedStitch());
        res.put("excessStitchPct", Math.round(excessPct * 100.0) / 100.0);
        res.put("flagged", flagged);
        res.put("status", flagged ? "EXCESS STITCH ALERT" : "WITHIN APPROVED SPEC");
        res.put("seamSpec", spec.seamSpec());
        return res;
    }
}
