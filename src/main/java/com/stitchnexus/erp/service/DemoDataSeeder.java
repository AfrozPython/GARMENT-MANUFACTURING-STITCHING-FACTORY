package com.stitchnexus.erp.service;

import com.stitchnexus.erp.config.AppProperties;
import com.stitchnexus.erp.storage.DataRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;

/**
 * Seeds 100 DEMO employees, products, fabrics, orders, machines, quality records,
 * and all 5 required demonstration cases on first startup when workbooks are empty.
 */
@Component
public class DemoDataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final DataRepository repo;
    private final AppProperties props;

    public DemoDataSeeder(DataRepository repo, AppProperties props) {
        this.repo = repo;
        this.props = props;
    }

    @PostConstruct
    public void seedIfEmpty() {
        if (!props.isSeedDemoData()) return;
        if (!repo.findAll("Employees").isEmpty()) {
            log.info("Existing employee data found; skipping demo seeding.");
            return;
        }
        log.info("Seeding STITCH NEXUS DEMO dataset (100 employees + 5 core factory test cases)...");
        seedEmployees();
        seedAttendanceAndShifts();
        seedProductsAndBom();
        seedCustomersAndSuppliers();
        seedFabricsAndConsumption();
        seedOrdersBatchesAndStages();
        seedCuttingStitchingAndFinishing();
        seedQualityDefectAndRework();
        seedMachinesAndDowntime();
        seedPayrollAndIncentives();
        seedExportsInvoicesAndExpenses();
        log.info("Demo dataset seeding completed.");
    }

    private void seedEmployees() {
        String[] firstNames = {"Ramesh", "Suresh", "Anil", "Sunita", "Kavita", "Manoj", "Pooja", "Rajesh", "Deepa", "Vikas",
                "Neha", "Sanjay", "Rekha", "Arvind", "Meena", "Kiran", "Prakash", "Geeta", "Nitin", "Shalini"};
        String[] lastNames = {"Kumar", "Sharma", "Verma", "Patel", "Singh", "Yadav", "Gupta", "Das", "Nair", "Rao"};
        String[] depts = {
                "Stitching Department", "Stitching Department", "Stitching Department", "Stitching Department",
                "Cutting Department", "Finishing Department", "Quality Control", "Ironing Department",
                "Packing Department", "Warehouse"
        };
        String[] skills = {
                "Shirt Stitching", "Trouser Stitching", "Jeans Stitching", "T-Shirt Stitching", "Tent Stitching",
                "Collar Stitching", "Sleeve Stitching", "Button Attachment", "Overlock", "Flatlock",
                "Hemming", "Fabric Cutting", "Thread Trimming", "Ironing", "Finishing", "Quality Inspection", "Packing"
        };
        String[] empTypes = {"Piece-Rate", "Monthly", "Daily Wage", "Hybrid"};

        List<Map<String, String>> list = new ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            String empId = String.format("EMP-%03d", i);
            String dept;
            String desig;
            String skill;
            String empType;
            if (i <= 45) {
                dept = "Stitching Department";
                desig = "Tailor / Machine Operator";
                skill = skills[(i - 1) % 11];
                empType = (i == 14 || i % 3 == 0) ? "Piece-Rate" : "Hybrid";
            } else if (i <= 55) {
                dept = "Cutting Department";
                desig = "Master Cutter";
                skill = "Fabric Cutting";
                empType = "Monthly";
            } else if (i <= 65) {
                dept = "Quality Control";
                desig = "QC Inspector";
                skill = "Quality Inspection";
                empType = "Monthly";
            } else if (i <= 75) {
                dept = "Finishing Department";
                desig = "Finishing Operator";
                skill = (i % 2 == 0) ? "Thread Trimming" : "Finishing";
                empType = "Daily Wage";
            } else if (i <= 82) {
                dept = "Ironing Department";
                desig = "Steam Press Operator";
                skill = "Ironing";
                empType = "Daily Wage";
            } else if (i <= 88) {
                dept = "Packing Department";
                desig = "Packer";
                skill = "Packing";
                empType = "Daily Wage";
            } else if (i <= 92) {
                dept = (i <= 90) ? "Warehouse" : "Maintenance";
                desig = (i <= 90) ? "Storekeeper" : "Machine Technician";
                skill = "Finishing";
                empType = "Monthly";
            } else {
                dept = (i <= 95) ? "Production Management" : "Administration";
                desig = (i <= 95) ? "Production Supervisor" : "Manager / Admin";
                skill = "Quality Inspection";
                empType = "Monthly";
            }

            Map<String, String> m = new LinkedHashMap<>();
            m.put("Employee_ID", empId);
            m.put("Employee_Name", firstNames[(i - 1) % firstNames.length] + " " + lastNames[(i - 1) % lastNames.length] + " [DEMO]");
            m.put("Photograph", "");
            m.put("Phone_Number", String.format("+91-98110%05d", 10000 + i));
            m.put("Address", "Sector " + ((i % 25) + 1) + ", Okhla Industrial Area, New Delhi");
            m.put("Joining_Date", LocalDate.now().minusMonths(6 + (i % 36)).toString());
            m.put("Department", dept);
            m.put("Designation", desig);
            m.put("Skill_Category", skill);
            m.put("Experience_Years", String.valueOf(1 + (i % 12)));
            m.put("Employment_Type", empType);
            m.put("Monthly_Salary", empType.equals("Monthly") ? String.valueOf(18000 + (i % 10) * 1500) : (empType.equals("Hybrid") ? "11000" : "0"));
            m.put("Daily_Wage", empType.equals("Daily Wage") ? String.valueOf(580 + (i % 5) * 40) : "0");
            m.put("Per_Piece_Rate", (empType.equals("Piece-Rate") || empType.equals("Hybrid")) ? String.valueOf(18 + (i % 6) * 2) : "0");
            m.put("Hourly_Rate", String.valueOf(85 + (i % 4) * 10));
            m.put("Bank_Details", "SBI-XXXX" + String.format("%04d", 4000 + i));
            m.put("Emergency_Contact", String.format("+91-99100%05d", 20000 + i));
            m.put("Employee_Status", (i == 99) ? "On Leave" : "Active");
            m.put("Record_Source", "DEMO");
            list.add(m);
        }
        repo.replaceAll("Employees", list);
    }

    private void seedAttendanceAndShifts() {
        String today = LocalDate.now().toString();
        List<Map<String, String>> att = new ArrayList<>();
        List<Map<String, String>> shifts = new ArrayList<>();
        List<Map<String, String>> emps = repo.findAll("Employees");
        for (int i = 0; i < emps.size(); i++) {
            Map<String, String> e = emps.get(i);
            int idx = i + 1;
            String status = (idx % 20 == 0) ? "Absent" : (idx % 15 == 0 ? "Paid Leave" : (idx % 12 == 0 ? "Half Day" : "Present"));
            String ot = (idx == 14 || idx % 7 == 0) && status.equals("Present") ? "2.0" : "0.0";
            String late = (idx % 9 == 0 && status.equals("Present")) ? "Yes (18m)" : "No";
            String shift = (idx <= 70) ? "Shift A (08:00-16:45)" : "Shift B (14:00-22:45)";

            Map<String, String> a = new LinkedHashMap<>();
            a.put("Attendance_ID", String.format("ATT-%04d", idx));
            a.put("Employee_ID", e.get("Employee_ID"));
            a.put("Employee_Name", e.get("Employee_Name"));
            a.put("Department", e.get("Department"));
            a.put("Date", today);
            a.put("Shift", shift);
            a.put("In_Time", status.equals("Absent") || status.equals("Paid Leave") ? "-" : (late.startsWith("Yes") ? "08:18" : "08:00"));
            a.put("Out_Time", status.equals("Absent") || status.equals("Paid Leave") ? "-" : (ot.equals("2.0") ? "18:45" : (status.equals("Half Day") ? "12:30" : "16:45")));
            a.put("Total_Working_Hours", status.equals("Absent") || status.equals("Paid Leave") ? "0" : (status.equals("Half Day") ? "4.0" : (ot.equals("2.0") ? "10.0" : "8.0")));
            a.put("Break_Duration_Mins", status.equals("Present") ? "45" : "0");
            a.put("Overtime_Hours", ot);
            a.put("Attendance_Status", status);
            a.put("Late_Arrival", late);
            a.put("Early_Departure", status.equals("Half Day") ? "Yes" : "No");
            a.put("Approved_Leave", status.equals("Paid Leave") ? "Yes" : "No");
            a.put("Absence_Reason", status.equals("Absent") ? "Unplanned Absence" : (status.equals("Paid Leave") ? "Personal Leave" : ""));
            a.put("Record_Source", "DEMO");
            att.add(a);

            if (idx <= 30) {
                Map<String, String> sh = new LinkedHashMap<>();
                sh.put("Shift_Record_ID", String.format("SHF-%03d", idx));
                sh.put("Shift_Name", shift);
                sh.put("Start_Time", shift.startsWith("Shift A") ? "08:00" : "14:00");
                sh.put("End_Time", shift.startsWith("Shift A") ? "16:45" : "22:45");
                sh.put("Break_Minutes", "45");
                sh.put("Employee_ID", e.get("Employee_ID"));
                sh.put("Employee_Name", e.get("Employee_Name"));
                sh.put("Department", e.get("Department"));
                sh.put("Effective_Date", today);
                sh.put("Shift_Status", "Active");
                sh.put("Record_Source", "DEMO");
                shifts.add(sh);
            }
        }
        repo.replaceAll("Employee_Attendance", att);
        repo.replaceAll("Employee_Shift_Records", shifts);
    }

    private void seedProductsAndBom() {
        List<Map<String, String>> prods = List.of(
            prod("PRD-SH01", "Classic Oxford Formal Shirt", "Men's & Women's Garments", "Formal Shirts", "Cotton Oxford", "Slim Fit Button-Down", "18.5", "620", "Yes"),
            prod("PRD-JN01", "Selvedge Stretch Denim Jeans", "Men's & Women's Garments", "Jeans and Denim Products", "Denim", "5-Pocket Straight Fit", "24.0", "890", "Yes"),
            prod("PRD-TS01", "Combed Cotton Crew T-Shirt", "Men's & Women's Garments", "T-Shirts", "Jersey", "180 GSM Crew Neck", "9.5", "280", "Yes"),
            prod("PRD-CP01", "Children's Chino Pants", "Children's Garments", "Children's Pants", "Cotton Twill", "Adjustable Waist Chino", "14.0", "410", "Yes"),
            prod("PRD-TN01", "Nordic Kids Indoor Play Tent", "Export Textile Products", "Children's Play Tents", "Tent Fabric", "EN-71 Teepee with Mesh Window", "32.0", "1850", "Yes"),
            prod("PRD-WK01", "Industrial Hi-Vis Work Jacket", "Men's & Women's Garments", "Workwear", "Canvas", "Reflective Tape Heavy Duty", "28.0", "1150", "Yes")
        );
        repo.replaceAll("Products", prods);

        List<Map<String, String>> variants = List.of(
            variant("VAR-001", "PRD-SH01", "Classic Oxford Formal Shirt", "S", "White", "38 in", "28.5 in", "1.45", "95"),
            variant("VAR-002", "PRD-SH01", "Classic Oxford Formal Shirt", "M", "White", "40 in", "29.5 in", "1.55", "102"),
            variant("VAR-003", "PRD-SH01", "Classic Oxford Formal Shirt", "L", "Sky Blue", "42 in", "30.5 in", "1.65", "110"),
            variant("VAR-004", "PRD-SH01", "Classic Oxford Formal Shirt", "XL", "Sky Blue", "44 in", "31.5 in", "1.75", "116"),
            variant("VAR-005", "PRD-SH01", "Classic Oxford Formal Shirt", "XXL", "Navy", "46 in", "32.0 in", "1.85", "122"),
            variant("VAR-006", "PRD-TN01", "Nordic Kids Indoor Play Tent", "Standard 120x120cm", "Sage & Cream", "120x120 cm", "150 cm", "5.80", "320")
        );
        repo.replaceAll("Product_Size_Variants", variants);

        List<Map<String, String>> boms = List.of(
            bom("BOM-001", "PRD-SH01", "Classic Oxford Formal Shirt", "Main Fabric", "100% Cotton Oxford 135 GSM", "1.60", "Meters", "165", "264.00", "3"),
            bom("BOM-002", "PRD-SH01", "Classic Oxford Formal Shirt", "Collar Fabric", "Fused Interlining + Oxford", "0.20", "Meters", "180", "36.00", "2"),
            bom("BOM-003", "PRD-SH01", "Classic Oxford Formal Shirt", "Buttons", "Mother-of-Pearl 4-Hole", "9", "Pieces", "2.5", "22.50", "2"),
            bom("BOM-004", "PRD-SH01", "Classic Oxford Formal Shirt", "Sewing Thread", "Poly-Core Spun 40/2", "110", "Meters", "0.12", "13.20", "5"),
            bom("BOM-005", "PRD-SH01", "Classic Oxford Formal Shirt", "Labels & Packaging", "Woven Label + Polybag", "1", "Set", "18", "18.00", "1"),
            bom("BOM-006", "PRD-TN01", "Nordic Kids Indoor Play Tent", "Main Tent Fabric", "Organic Cotton Canvas 260 GSM", "5.80", "Meters", "210", "1218.00", "4"),
            bom("BOM-007", "PRD-TN01", "Nordic Kids Indoor Play Tent", "Mesh Fabric", "Breathable Safety Mesh", "0.80", "Meters", "140", "112.00", "3"),
            bom("BOM-008", "PRD-TN01", "Nordic Kids Indoor Play Tent", "Zippers & Poles", "Child-Safe Zip + Pine Poles", "1", "Set", "260", "260.00", "2")
        );
        repo.replaceAll("Product_BOM", boms);
    }

    private Map<String, String> prod(String code, String name, String cat, String sub, String fab, String design, String smv, String price, String exp) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Product_Code", code); m.put("Product_Name", name); m.put("Product_Category", cat);
        m.put("Sub_Category", sub); m.put("Fabric_Type", fab); m.put("Design_Spec", design);
        m.put("Standard_SMV", smv); m.put("Base_Price_INR", price); m.put("Export_Eligible", exp);
        m.put("Status", "Active"); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> variant(String id, String code, String name, String sz, String col, String chest, String len, String fab, String thr) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Variant_ID", id); m.put("Product_Code", code); m.put("Product_Name", name);
        m.put("Size", sz); m.put("Colour", col); m.put("Chest_Waist_Spec", chest); m.put("Length_Spec", len);
        m.put("Fabric_Consumption_M", fab); m.put("Thread_Consumption_M", thr); m.put("SKU_Barcode", "SN-" + id);
        m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> bom(String id, String code, String name, String cat, String mat, String qty, String unit, String cost, String stdCost, String allow) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("BOM_ID", id); m.put("Product_Code", code); m.put("Product_Name", name);
        m.put("Component_Category", cat); m.put("Material_Name", mat); m.put("Standard_Qty_Per_Unit", qty);
        m.put("Unit", unit); m.put("Unit_Cost_INR", cost); m.put("Standard_Material_Cost", stdCost);
        m.put("Allowance_Pct", allow); m.put("Supplier_ID", "SUP-001"); m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedCustomersAndSuppliers() {
        repo.replaceAll("Customers", List.of(
            cust("CUS-001", "Nordic Kids Living GmbH", "Lukas Weber", "+49-30-901820", "lukas@nordickids.de", "Berlin", "Germany", "Export", "DE-VAT-88412", "Net 45"),
            cust("CUS-002", "Vanguard Menswear India Pvt Ltd", "Rohit Kapoor", "+91-9820112233", "rohit@vanguardmens.in", "Mumbai", "India", "Domestic", "27AABCV1234F1Z5", "Net 30"),
            cust("CUS-003", "ScandiHome Textiles AB", "Astrid Lindqvist", "+46-8-501234", "astrid@scandihome.se", "Stockholm", "Sweden", "Export", "SE-556789123401", "LC 60 Days"),
            cust("CUS-004", "Metro Urban Apparel", "Siddharth Jain", "+91-9811445566", "siddharth@metrourban.in", "Gurugram", "India", "Domestic", "06AABCM4567K1Z2", "Net 30")
        ));
        repo.replaceAll("Suppliers", List.of(
            sup("SUP-001", "Arvind Mills Textile Division", "Cotton, Oxford Fabric, Denim", "Harish Desai", "+91-9825011223", "sales@arvindmills-demo.in", "Ahmedabad", "24AAACA1234B1Z1", "Net 30", "96.5", "95.0", "1850000"),
            sup("SUP-002", "Tirupur Knitwear Fabrics", "Jersey, Fleece, Polyester", "Karthik S", "+91-9842211990", "karthik@tirupurknits-demo.in", "Tirupur", "33AABCT9988D1Z8", "Net 45", "94.0", "92.5", "920000"),
            sup("SUP-003", "Suraj Canvas & Tent Textiles", "Tent Fabric, Canvas, Waterproof Fabric, Nylon", "Mohan Lal", "+91-9810334455", "mohan@surajcanvas-demo.in", "Panipat", "06AABCS7766E1Z4", "Net 30", "97.2", "96.0", "1420000")
        ));
    }

    private Map<String, String> cust(String id, String comp, String contact, String ph, String em, String addr, String ctry, String cat, String gst, String terms) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Customer_ID", id); m.put("Company_Name", comp); m.put("Contact_Person", contact);
        m.put("Phone", ph); m.put("Email", em); m.put("Address", addr); m.put("Country", ctry);
        m.put("Customer_Category", cat); m.put("GST_VAT_Details", gst); m.put("Payment_Terms", terms);
        m.put("Total_Orders", "3"); m.put("Status", "Active"); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> sup(String id, String comp, String cats, String contact, String ph, String em, String addr, String gst, String terms, String q, String otd, String tot) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Supplier_ID", id); m.put("Supplier_Company", comp); m.put("Fabric_Categories", cats);
        m.put("Contact_Person", contact); m.put("Phone", ph); m.put("Email", em); m.put("Address", addr);
        m.put("GST_Number", gst); m.put("Payment_Terms", terms); m.put("Quality_Score", q);
        m.put("On_Time_Delivery_Pct", otd); m.put("Total_Purchases_INR", tot); m.put("Status", "Active");
        m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedFabricsAndConsumption() {
        repo.replaceAll("Fabric_Master", List.of(
            fab("FAB-001", "Oxford Cotton White 135GSM", "SUP-001", "Arvind Mills Textile Division", "Oxford Fabric", "White", "135", "58", "RL-101", "1200", "165", "1150", "Rack A-1", "Approved"),
            fab("FAB-002", "Indigo Stretch Denim 11oz", "SUP-001", "Arvind Mills Textile Division", "Denim", "Indigo", "370", "60", "RL-204", "1500", "240", "1320", "Rack B-2", "Approved"),
            fab("FAB-003", "Combed Cotton Jersey 180GSM", "SUP-002", "Tirupur Knitwear Fabrics", "Jersey", "Navy Blue", "180", "62", "RL-309", "2400", "110", "1835", "Rack C-1", "Approved"),
            fab("FAB-004", "Organic Tent Canvas 260GSM", "SUP-003", "Suraj Canvas & Tent Textiles", "Tent Fabric", "Sage & Cream", "260", "60", "RL-412", "2000", "210", "1680", "Rack D-3", "Approved"),
            fab("FAB-005", "Waterproof Ripstop Nylon", "SUP-003", "Suraj Canvas & Tent Textiles", "Waterproof Fabric", "Olive", "190", "58", "RL-501", "800", "195", "760", "Rack D-4", "Approved")
        ));

        repo.replaceAll("Fabric_Inventory", List.of(
            inv("INV-001", "FAB-001", "Oxford Cotton White 135GSM", "Oxford Fabric", "White", "600", "1200", "650", "610", "20", "5", "15", "1150", "300"),
            inv("INV-002", "FAB-002", "Indigo Stretch Denim 11oz", "Denim", "Indigo", "500", "1500", "680", "650", "10", "0", "20", "1320", "400"),
            inv("INV-003", "FAB-003", "Combed Cotton Jersey 180GSM", "Jersey", "Navy Blue", "400", "2400", "965", "880", "0", "20", "65", "1835", "500"),
            inv("INV-004", "FAB-004", "Organic Tent Canvas 260GSM", "Tent Fabric", "Sage & Cream", "300", "2000", "620", "595", "0", "0", "25", "1680", "350")
        ));

        // Case 4: Fabric Wastage — 500 metres issued, 65 metres wasted (13.0%)
        repo.replaceAll("Fabric_Consumption", List.of(
            cons("CON-001", LocalDate.now().minusDays(1).toString(), "PO-2026-003", "BAT-003", "PRD-TS01", "FAB-003", "Combed Cotton Jersey 180GSM", "500", "435", "65", "0", "410", "1.06", "0.95", "13.0", "HIGH WASTAGE ALERT (>5%)", "Case 4 Demo: 65m waste on 500m issued"),
            cons("CON-002", LocalDate.now().toString(), "PO-2026-001", "BAT-001", "PRD-SH01", "FAB-001", "Oxford Cotton White 135GSM", "420", "402", "12", "6", "250", "1.61", "1.60", "2.86", "NORMAL", "Within BOM allowance")
        ));

        repo.replaceAll("Wastage_Records", List.of(
            waste("WST-001", LocalDate.now().minusDays(1).toString(), "PO-2026-003", "BAT-003", "FAB-003", "Combed Cotton Jersey 180GSM", "Fabric Cutting", "End-bit & Marker Loss", "500", "65", "13.0", "7150", "Sub-optimal marker lay + edge defect on Roll RL-309")
        ));
    }

    private Map<String, String> fab(String id, String name, String supId, String supName, String type, String col, String gsm, String w, String roll, String len, String rate, String avail, String loc, String q) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Fabric_ID", id); m.put("Fabric_Name", name); m.put("Supplier_ID", supId); m.put("Supplier_Name", supName);
        m.put("Material_Type", type); m.put("Colour", col); m.put("GSM", gsm); m.put("Width_Inches", w);
        m.put("Roll_Number", roll); m.put("Length_Meters", len); m.put("Unit", "Meters"); m.put("Purchase_Rate_INR", rate);
        m.put("Available_Quantity", avail); m.put("Storage_Location", loc); m.put("Quality_Status", q); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> inv(String id, String fid, String fname, String type, String col, String open, String pur, String iss, String con, String ret, String rej, String wst, String close, String reord) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Inventory_ID", id); m.put("Fabric_ID", fid); m.put("Fabric_Name", fname); m.put("Material_Type", type);
        m.put("Colour", col); m.put("Opening_Stock", open); m.put("Purchased_Fabric", pur); m.put("Issued_To_Production", iss);
        m.put("Consumed_Fabric", con); m.put("Returned_Fabric", ret); m.put("Rejected_Fabric", rej); m.put("Wasted_Fabric", wst);
        m.put("Closing_Stock", close); m.put("Reorder_Level", reord); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> cons(String id, String dt, String po, String bat, String pcode, String fid, String fname, String iss, String con, String wst, String ret, String gar, String cpg, String bom, String wpct, String flag, String rem) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Consumption_ID", id); m.put("Date", dt); m.put("Production_Order_ID", po); m.put("Batch_ID", bat);
        m.put("Product_Code", pcode); m.put("Fabric_ID", fid); m.put("Fabric_Name", fname);
        m.put("Issued_Meters", iss); m.put("Consumed_Meters", con); m.put("Wasted_Meters", wst);
        m.put("Returned_Meters", ret); m.put("Garments_Produced", gar); m.put("Consumption_Per_Garment", cpg);
        m.put("BOM_Standard_Per_Garment", bom); m.put("Wastage_Pct", wpct); m.put("Variance_Flag", flag);
        m.put("Remarks", rem); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> waste(String id, String dt, String po, String bat, String fid, String fname, String stg, String wtype, String iss, String wst, String pct, String loss, String cause) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Wastage_ID", id); m.put("Date", dt); m.put("Production_Order_ID", po); m.put("Batch_ID", bat);
        m.put("Fabric_ID", fid); m.put("Fabric_Name", fname); m.put("Stage", stg); m.put("Wastage_Type", wtype);
        m.put("Issued_Qty_M", iss); m.put("Wasted_Qty_M", wst); m.put("Wastage_Pct", pct);
        m.put("Estimated_Loss_INR", loss); m.put("Cause_Analysis", cause); m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedOrdersBatchesAndStages() {
        String today = LocalDate.now().toString();
        repo.replaceAll("Production_Orders", List.of(
            order("PO-2026-001", "Vanguard Menswear India Pvt Ltd", "VM-8812", "Men's & Women's Garments", "Classic Oxford Formal Shirt", "PRD-SH01", "Oxford Fabric", "White", "Slim Fit", "S:100,M:200,L:300,XL:250,XXL:150", "1000", "720", LocalDate.now().minusDays(12).toString(), LocalDate.now().plusDays(6).toString(), "High", "In Stitching", "Domestic", "LOW"),
            order("PO-2026-002", "Metro Urban Apparel", "MU-4401", "Men's & Women's Garments", "Selvedge Stretch Denim Jeans", "PRD-JN01", "Denim", "Indigo", "5-Pocket Straight", "S:100,M:200,L:250,XL:150,XXL:50", "750", "510", LocalDate.now().minusDays(10).toString(), LocalDate.now().plusDays(8).toString(), "Medium", "In-Process QC", "Domestic", "LOW"),
            // Case 3: Production Delay — 1,000 T-Shirts, 600 completed, 400 pending, deadline approaching
            order("PO-2026-003", "Metro Urban Apparel", "MU-4455", "Men's & Women's Garments", "Combed Cotton Crew T-Shirt", "PRD-TS01", "Jersey", "Navy Blue", "Crew Neck", "S:150,M:300,L:300,XL:150,XXL:100", "1000", "600", LocalDate.now().minusDays(14).toString(), LocalDate.now().plusDays(2).toString(), "Urgent", "Delayed - Stitching Bottleneck", "Domestic", "HIGH DELAY RISK"),
            order("PO-2026-004", "Vanguard Menswear India Pvt Ltd", "VM-8890", "Children's Garments", "Children's Chino Pants", "PRD-CP01", "Cotton Twill", "Khaki", "Adjustable Waist", "S:100,M:150,L:150,XL:100", "500", "500", LocalDate.now().minusDays(20).toString(), LocalDate.now().minusDays(1).toString(), "Normal", "Completed & Dispatched", "Domestic", "NONE"),
            order("PO-2026-005", "Nordic Kids Living GmbH", "NK-EU-2026-09", "Export Textile Products", "Nordic Kids Indoor Play Tent", "PRD-TN01", "Tent Fabric", "Sage & Cream", "EN-71 Teepee", "Standard 120x120cm:300", "300", "195", LocalDate.now().minusDays(9).toString(), LocalDate.now().plusDays(11).toString(), "High", "In Stitching & Seam Sealing", "Export", "MEDIUM")
        ));

        repo.replaceAll("Production_Batches", List.of(
            batch("BAT-001", "PO-2026-001", "PRD-SH01", "Classic Oxford Formal Shirt", "L", "White", "300", "240", "5", "15", "Stitching", "Stitching Department", "EMP-093", "In Progress"),
            batch("BAT-002", "PO-2026-002", "PRD-JN01", "Selvedge Stretch Denim Jeans", "M", "Indigo", "200", "160", "2", "6", "In-Process Quality Inspection", "Quality Control", "EMP-061", "In Progress"),
            batch("BAT-003", "PO-2026-003", "PRD-TS01", "Combed Cotton Crew T-Shirt", "L", "Navy Blue", "400", "220", "4", "12", "Stitching", "Stitching Department", "EMP-093", "Delayed"),
            batch("BAT-004", "PO-2026-005", "PRD-TN01", "Nordic Kids Indoor Play Tent", "Standard", "Sage & Cream", "300", "195", "1", "4", "Stitching", "Stitching Department", "EMP-093", "In Progress")
        ));

        String[] stages = {
            "Customer Order Confirmation", "Product Design and Specification", "Fabric Procurement",
            "Fabric Inspection", "Pattern Making", "Fabric Cutting", "Cutting Quality Inspection",
            "Component Bundling", "Stitching", "In-Process Quality Inspection", "Rework and Defect Correction",
            "Thread Trimming", "Ironing", "Final Quality Inspection", "Folding", "Labelling",
            "Packing", "Finished Goods Inventory", "Dispatch"
        };
        List<Map<String, String>> stageRows = new ArrayList<>();
        for (int i = 0; i < stages.length; i++) {
            Map<String, String> s = new LinkedHashMap<>();
            s.put("Stage_Record_ID", String.format("STG-%03d", i + 1));
            s.put("Stage_Sequence", String.valueOf(i + 1));
            s.put("Stage_Name", stages[i]);
            s.put("Production_Order_ID", "PO-2026-001");
            s.put("Batch_ID", "BAT-001");
            s.put("Department", i < 5 ? "Production Management" : (i < 8 ? "Cutting Department" : (i < 11 ? "Stitching Department" : (i < 14 ? "Finishing Department" : "Packing Department"))));
            s.put("Assigned_Employee", "EMP-093");
            s.put("Planned_Qty", "300");
            s.put("Completed_Qty", i < 8 ? "300" : (i == 8 ? "240" : "0"));
            s.put("Rejected_Qty", i == 8 ? "5" : "0");
            s.put("Rework_Qty", i == 8 ? "15" : "0");
            s.put("Start_Time", today + " 08:00");
            s.put("End_Time", i < 8 ? today + " 16:00" : "");
            s.put("Standard_Time_Mins", "180");
            s.put("Actual_Time_Mins", i < 8 ? "172" : (i == 8 ? "245" : "0"));
            s.put("Delay_Reason", i == 8 ? "Machine MC-004 thread tension adjustment + rework" : "");
            s.put("Stage_Status", i < 8 ? "Completed" : (i == 8 ? "In Progress (Bottleneck)" : "Pending"));
            s.put("Record_Source", "DEMO");
            stageRows.add(s);
        }
        repo.replaceAll("Production_Stages", stageRows);
    }

    private Map<String, String> order(String id, String cust, String custNo, String cat, String pname, String pcode, String fab, String col, String des, String sizes, String tot, String comp, String start, String exp, String prio, String stat, String mkt, String risk) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Production_Order_ID", id); m.put("Customer_Name", cust); m.put("Customer_Order_Number", custNo);
        m.put("Product_Category", cat); m.put("Product_Name", pname); m.put("Product_Code", pcode);
        m.put("Fabric_Type", fab); m.put("Fabric_Colour", col); m.put("Design", des);
        m.put("Size_Breakdown", sizes); m.put("Total_Order_Qty", tot); m.put("Completed_Qty", comp);
        m.put("Order_Date", start); m.put("Production_Start_Date", start); m.put("Expected_Completion_Date", exp);
        m.put("Priority", prio); m.put("Production_Manager", "Suresh Nair (EMP-092)"); m.put("Production_Status", stat);
        m.put("Order_Market_Type", mkt); m.put("Delay_Risk_Flag", risk); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> batch(String bid, String po, String pcode, String pname, String sz, String col, String qty, String comp, String rej, String rew, String stg, String dept, String sup, String stat) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Batch_ID", bid); m.put("Production_Order_ID", po); m.put("Product_Code", pcode);
        m.put("Product_Name", pname); m.put("Size", sz); m.put("Colour", col); m.put("Batch_Qty", qty);
        m.put("Completed_Qty", comp); m.put("Rejected_Qty", rej); m.put("Rework_Qty", rew);
        m.put("Current_Stage", stg); m.put("Assigned_Department", dept); m.put("Assigned_Supervisor", sup);
        m.put("Batch_Status", stat); m.put("Start_Date", LocalDate.now().minusDays(6).toString());
        m.put("Target_Date", LocalDate.now().plusDays(4).toString()); m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedCuttingStitchingAndFinishing() {
        String today = LocalDate.now().toString();
        repo.replaceAll("Cutting_Records", List.of(
            cut("CUT-001", today, "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "FAB-001", "L", "50", "300", "298", "2", "420", "402", "12", "EMP-046", "Approved"),
            cut("CUT-002", today, "PO-2026-003", "BAT-003", "Combed Cotton Crew T-Shirt", "FAB-003", "L", "65", "400", "395", "5", "500", "435", "65", "EMP-047", "Excess Waste Flagged")
        ));

        // Case 1: Excess Stitching (EMP-014: standard 180, actual 225 -> +25.0%)
        // Case 2: Poor Quality (100 shirts, 15 rework, 5 rejected, 80 accepted)
        List<Map<String, String>> stitch = List.of(
            stitchRec("STR-001", today, "Shift A", "EMP-014", "Arvind Rao [DEMO]", "PO-2026-001", "BAT-001", "Formal Shirt", "Slim Fit", "L", "100", "100", "80", "5", "15", "2.8", "3.4", "MC-001", "Collar Attachment", "Poly-Core 40/2", "180", "225", "25.0", "EXCESS STITCH ALERT", "Excessive Stitching", "EMP-093", "Case 1 & 2 Demo: EMP-014 recorded 225 stitches vs 180 std (+25%); 100 shirts -> 80 accepted, 15 rework, 5 rejected"),
            stitchRec("STR-002", today, "Shift A", "EMP-001", "Ramesh Kumar [DEMO]", "PO-2026-001", "BAT-001", "Formal Shirt", "Slim Fit", "L", "120", "120", "117", "1", "2", "2.2", "2.1", "MC-002", "Side Seam Stitching", "Poly-Core 40/2", "240", "244", "1.67", "NORMAL", "None", "EMP-093", "High efficiency & FPY"),
            stitchRec("STR-003", today, "Shift A", "EMP-002", "Suresh Sharma [DEMO]", "PO-2026-002", "BAT-002", "Trousers & Jeans", "5-Pocket", "M", "90", "88", "84", "1", "3", "3.5", "3.6", "MC-003", "Waistband Stitching", "Core Spun 20/3", "260", "265", "1.92", "NORMAL", "Loose Stitching", "EMP-093", "Minor tension adjustment"),
            stitchRec("STR-004", today, "Shift A", "EMP-005", "Kavita Singh [DEMO]", "PO-2026-003", "BAT-003", "T-Shirt", "Crew Neck", "L", "200", "180", "174", "2", "4", "1.4", "1.55", "MC-004", "Neck Rib Attachment", "Texturized Poly", "130", "134", "3.08", "NORMAL", "Skipped Stitch", "EMP-093", "Machine MC-004 slowed down"),
            stitchRec("STR-005", today, "Shift B", "EMP-018", "Meena Das [DEMO]", "PO-2026-005", "BAT-004", "Children's Play Tent", "EN-71 Teepee", "Standard", "70", "68", "67", "0", "1", "4.2", "4.1", "MC-005", "Panel Stitching", "Heavy Nylon 30/3", "320", "325", "1.56", "NORMAL", "None", "EMP-093", "Export quality passed")
        );
        repo.replaceAll("Stitching_Records", stitch);

        List<Map<String, String>> empProd = new ArrayList<>();
        for (Map<String, String> sr : stitch) {
            Map<String, String> ep = new LinkedHashMap<>();
            ep.put("Emp_Prod_ID", "EPR-" + sr.get("Stitching_Record_ID").substring(4));
            ep.put("Date", sr.get("Date")); ep.put("Employee_ID", sr.get("Employee_ID"));
            ep.put("Employee_Name", sr.get("Employee_Name")); ep.put("Department", "Stitching Department");
            ep.put("Production_Order_ID", sr.get("Production_Order_ID")); ep.put("Batch_ID", sr.get("Batch_ID"));
            ep.put("Product_Name", sr.get("Product_Type")); ep.put("Operation", sr.get("Stitching_Operation"));
            ep.put("Assigned_Qty", sr.get("Assigned_Qty")); ep.put("Completed_Qty", sr.get("Completed_Qty"));
            ep.put("Accepted_Qty", sr.get("Accepted_Qty")); ep.put("Rejected_Qty", sr.get("Rejected_Qty"));
            ep.put("Rework_Qty", sr.get("Rework_Qty"));
            double stdM = Double.parseDouble(sr.get("Standard_Time_Per_Piece")) * Double.parseDouble(sr.get("Completed_Qty"));
            double actM = Double.parseDouble(sr.get("Actual_Time_Per_Piece")) * Double.parseDouble(sr.get("Completed_Qty"));
            ep.put("Standard_Minutes", String.format(Locale.US, "%.1f", stdM));
            ep.put("Actual_Minutes", String.format(Locale.US, "%.1f", actM));
            ep.put("Efficiency_Pct", String.format(Locale.US, "%.1f", (stdM / Math.max(1, actM)) * 100.0));
            double fpy = Double.parseDouble(sr.get("Accepted_Qty")) / Math.max(1, Double.parseDouble(sr.get("Completed_Qty"))) * 100.0;
            ep.put("Quality_Score", String.format(Locale.US, "%.1f", fpy));
            ep.put("Record_Source", "DEMO");
            empProd.add(ep);
        }
        repo.replaceAll("Employee_Production", empProd);

        repo.replaceAll("Finishing_Records", List.of(
            fin("FIN-001", today, "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "EMP-068", "240", "Yes", "Yes", "240", "Yes", "Yes", "240", "0", "EMP-093", "Completed"),
            fin("FIN-002", today, "PO-2026-004", "BAT-005", "Children's Chino Pants", "EMP-070", "500", "Yes", "Yes", "500", "Yes", "Yes", "500", "0", "EMP-093", "Completed")
        ));
        repo.replaceAll("Packing_Records", List.of(
            pack("PCK-001", "PO-2026-004", "BAT-005", "Children's Chino Pants", "M/L", "Khaki", "500", "CTN-101..110", "145.0", "5-Ply Export Carton", "8901234567890", "EMP-083", today, "Packed")
        ));
        repo.replaceAll("Dispatch_Records", List.of(
            disp("DSP-001", "Vanguard Menswear India Pvt Ltd", "VM-8890", "Children's Chino Pants", "500", "10", today, "BlueDart Surface Cargo #BD9921", "India", LocalDate.now().minusDays(1).toString(), today, "No", "Dispatched", "INV-2026-004, E-Way Bill")
        ));
    }

    private Map<String, String> cut(String id, String dt, String po, String bat, String p, String fid, String sz, String lay, String pl, String act, String rej, String fiss, String fused, String wst, String emp, String qc) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Cutting_ID", id); m.put("Date", dt); m.put("Production_Order_ID", po); m.put("Batch_ID", bat);
        m.put("Product_Name", p); m.put("Fabric_ID", fid); m.put("Size", sz); m.put("Layer_Count", lay);
        m.put("Planned_Cut_Qty", pl); m.put("Actual_Cut_Qty", act); m.put("Rejected_Cut_Qty", rej);
        m.put("Fabric_Issued_M", fiss); m.put("Fabric_Used_M", fused); m.put("Cutting_Waste_M", wst);
        m.put("Cutter_Employee_ID", emp); m.put("QC_Status", qc); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> stitchRec(String id, String dt, String sh, String eid, String ename, String po, String bat, String pt, String style, String sz, String asg, String comp, String acc, String rej, String rew, String st, String at, String mc, String op, String thr, String stdC, String actC, String excPct, String flag, String def, String sup, String rem) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Stitching_Record_ID", id); m.put("Date", dt); m.put("Shift", sh); m.put("Employee_ID", eid);
        m.put("Employee_Name", ename); m.put("Department", "Stitching Department"); m.put("Production_Order_ID", po);
        m.put("Batch_ID", bat); m.put("Product_Type", pt); m.put("Garment_Style", style); m.put("Size", sz);
        m.put("Assigned_Qty", asg); m.put("Completed_Qty", comp); m.put("Accepted_Qty", acc);
        m.put("Rejected_Qty", rej); m.put("Rework_Qty", rew); m.put("Standard_Time_Per_Piece", st);
        m.put("Actual_Time_Per_Piece", at); m.put("Machine_ID", mc); m.put("Stitching_Operation", op);
        m.put("Thread_Type", thr); m.put("Standard_Stitch_Count", stdC); m.put("Actual_Stitch_Count", actC);
        m.put("Excess_Stitch_Pct", excPct); m.put("Excess_Stitch_Flag", flag); m.put("Defect_Category", def);
        m.put("Supervisor_ID", sup); m.put("Remarks", rem); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> fin(String id, String dt, String po, String bat, String p, String emp, String tt, String b, String z, String ir, String mc, String fa, String lb, String rej, String sup, String st) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Finishing_ID", id); m.put("Date", dt); m.put("Production_Order_ID", po); m.put("Batch_ID", bat);
        m.put("Product_Name", p); m.put("Employee_ID", emp); m.put("Thread_Trimming_Qty", tt);
        m.put("Button_Inspection_OK", b); m.put("Zipper_Inspection_OK", z); m.put("Ironing_Qty", ir);
        m.put("Measurement_Check_OK", mc); m.put("Final_Appearance_OK", fa); m.put("Labelling_Qty", lb);
        m.put("Rejected_Qty", rej); m.put("Supervisor_ID", sup); m.put("Status", st); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> pack(String id, String po, String bat, String p, String sz, String col, String qty, String ctn, String wt, String pt, String bc, String emp, String dt, String st) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Packing_ID", id); m.put("Production_Order_ID", po); m.put("Batch_ID", bat); m.put("Product_Name", p);
        m.put("Size", sz); m.put("Colour", col); m.put("Packing_Qty", qty); m.put("Carton_Number", ctn);
        m.put("Carton_Weight_KG", wt); m.put("Packaging_Type", pt); m.put("Barcode", bc);
        m.put("Packing_Employee_ID", emp); m.put("Packing_Date", dt); m.put("Status", st); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> disp(String id, String cust, String ord, String p, String qty, String ctn, String dt, String tr, String ctry, String dl, String adl, String ot, String st, String docs) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Dispatch_ID", id); m.put("Customer_Name", cust); m.put("Order_Number", ord); m.put("Product_Name", p);
        m.put("Finished_Qty", qty); m.put("Carton_Count", ctn); m.put("Dispatch_Date", dt); m.put("Transport_Details", tr);
        m.put("Destination_Country", ctry); m.put("Delivery_Deadline", dl); m.put("Actual_Delivery_Date", adl);
        m.put("On_Time_Flag", ot); m.put("Dispatch_Status", st); m.put("Shipping_Documents", docs); m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedQualityDefectAndRework() {
        String today = LocalDate.now().toString();
        repo.replaceAll("Quality_Inspection", List.of(
            qi("QC-001", "Stitching Inspection", "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "EMP-014", "Collar Attachment", "EMP-061", "Ananya Sharma [DEMO]", today, "100", "80", "5", "15", "Excessive Stitching", "High", "Yes", "Re-train on collar stitch count & inspect MC-001 tension", "80.0", "Hold - Rework Required"),
            qi("QC-002", "In-Process Inspection", "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "EMP-001", "Side Seam Stitching", "EMP-061", "Ananya Sharma [DEMO]", today, "120", "117", "1", "2", "Loose Stitching", "Low", "Yes", "Minor thread tension trim", "97.5", "Approved"),
            qi("QC-003", "Stitching Inspection", "PO-2026-003", "BAT-003", "Combed Cotton Crew T-Shirt", "EMP-005", "Neck Rib Attachment", "EMP-062", "Neha Gupta [DEMO]", today, "180", "174", "2", "4", "Skipped Stitch", "Medium", "Yes", "Needle replacement on MC-004", "96.7", "Approved with Rework"),
            qi("QC-004", "Final Garment Inspection", "PO-2026-005", "BAT-004", "Nordic Kids Indoor Play Tent", "EMP-018", "Panel Stitching", "EMP-061", "Ananya Sharma [DEMO]", today, "68", "67", "0", "1", "Weak Seams", "Medium", "Yes", "Reinforced seam tape re-pressed", "98.5", "Approved")
        ));

        repo.replaceAll("Defect_Records", List.of(
            def("DEF-001", "QC-001", today, "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "Collar Attachment", "EMP-014", "MC-001", "Excessive Stitching", "Employee-Caused", "15", "High", "225 stitches vs 180 standard"),
            def("DEF-002", "QC-001", today, "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "Collar Attachment", "EMP-014", "MC-001", "Crooked Collar", "Employee-Caused", "5", "Critical", "Rejected due to fabric puckering"),
            def("DEF-003", "QC-003", today, "PO-2026-003", "BAT-003", "Combed Cotton Crew T-Shirt", "Neck Rib Attachment", "EMP-005", "MC-004", "Skipped Stitch", "Machine-Related", "6", "Medium", "Needle deflection on MC-004"),
            def("DEF-004", "QC-002", today, "PO-2026-001", "BAT-001", "Classic Oxford Formal Shirt", "Side Seam Stitching", "EMP-001", "MC-002", "Loose Stitching", "Material-Related", "3", "Low", "Thread cone knot"),
            def("DEF-005", "QC-004", today, "PO-2026-005", "BAT-004", "Nordic Kids Indoor Play Tent", "Panel Stitching", "EMP-018", "MC-005", "Weak Seams", "Specification-Issue", "1", "Medium", "Seam tape temp calibration")
        ));

        repo.replaceAll("Rework_Records", List.of(
            rew("RWK-001", "BAT-001", "PO-2026-001", "Classic Oxford Formal Shirt", "Excessive Stitching", "Employee-Caused", "Collar Attachment", "EMP-014", "EMP-015", today + " 11:00", today + " 13:30", "15", "Poly-Core Thread 45m", "420", "Passed Re-Inspection", "No"),
            rew("RWK-002", "BAT-003", "PO-2026-003", "Combed Cotton Crew T-Shirt", "Skipped Stitch", "Machine-Related", "Neck Rib Attachment", "EMP-005", "EMP-006", today + " 14:00", today + " 14:50", "4", "Texturized Poly 12m", "110", "Passed Re-Inspection", "Yes")
        ));
    }

    private Map<String, String> qi(String id, String stg, String po, String bat, String p, String emp, String op, String iid, String iname, String dt, String ins, String acc, String rej, String rew, String dtyp, String sev, String req, String act, String fpy, String app) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Inspection_ID", id); m.put("Inspection_Stage", stg); m.put("Production_Order_ID", po); m.put("Batch_ID", bat);
        m.put("Product_Name", p); m.put("Employee_ID", emp); m.put("Operation", op); m.put("Inspector_ID", iid);
        m.put("Inspector_Name", iname); m.put("Inspection_Date", dt); m.put("Inspected_Qty", ins); m.put("Accepted_Qty", acc);
        m.put("Rejected_Qty", rej); m.put("Rework_Qty", rew); m.put("Defect_Type", dtyp); m.put("Defect_Severity", sev);
        m.put("Rework_Required", req); m.put("Corrective_Action", act); m.put("FPY_Pct", fpy); m.put("Approval_Status", app);
        m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> def(String id, String iid, String dt, String po, String bat, String p, String op, String emp, String mc, String cat, String src, String cnt, String sev, String notes) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Defect_ID", id); m.put("Inspection_ID", iid); m.put("Date", dt); m.put("Production_Order_ID", po);
        m.put("Batch_ID", bat); m.put("Product_Name", p); m.put("Operation", op); m.put("Employee_ID", emp);
        m.put("Machine_ID", mc); m.put("Defect_Category", cat); m.put("Defect_Source", src); m.put("Defect_Count", cnt);
        m.put("Severity", sev); m.put("Notes", notes); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> rew(String id, String bat, String po, String p, String dtyp, String rc, String op, String oemp, String remp, String st, String et, String qty, String mat, String cost, String res, String rep) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Rework_ID", id); m.put("Original_Batch_ID", bat); m.put("Production_Order_ID", po); m.put("Product_Name", p);
        m.put("Defect_Type", dtyp); m.put("Root_Cause_Type", rc); m.put("Responsible_Operation", op);
        m.put("Original_Employee_ID", oemp); m.put("Rework_Employee_ID", remp); m.put("Rework_Start_Time", st);
        m.put("Rework_Completion_Time", et); m.put("Rework_Qty", qty); m.put("Material_Used", mat);
        m.put("Additional_Cost_INR", cost); m.put("Final_Inspection_Result", res); m.put("Repeat_Defect_Flag", rep);
        m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedMachinesAndDowntime() {
        String today = LocalDate.now().toString();
        repo.replaceAll("Machine_Records", List.of(
            mac("MC-001", "Single Needle Lockstitch #1", "Lockstitch", "Stitching Department", "Juki", "DDL-8700", "Running", "EMP-014", "Monthly", "8.0", "7.4", "0.4", "0.2", "92.5", "100", "2"),
            mac("MC-002", "5-Thread Overlock #1", "Overlock", "Stitching Department", "Brother", "M-952", "Running", "EMP-001", "Monthly", "8.0", "7.8", "0.2", "0.0", "97.5", "120", "0"),
            mac("MC-003", "Twin-Needle Chainstitch", "Chainstitch", "Stitching Department", "Kansai", "DLR-1508", "Running", "EMP-002", "Bi-Weekly", "8.0", "7.2", "0.5", "0.3", "90.0", "88", "1"),
            mac("MC-004", "4-Thread Overlock #2", "Overlock", "Stitching Department", "Jack", "E4S", "Maintenance Alert", "EMP-005", "Monthly", "8.0", "5.5", "0.5", "2.0", "68.8", "180", "6"),
            mac("MC-005", "Heavy Duty Walking Foot", "Heavy Lockstitch", "Stitching Department", "Juki", "DU-1181N", "Running", "EMP-018", "Monthly", "8.0", "7.6", "0.4", "0.0", "95.0", "68", "0"),
            mac("MC-006", "Automatic Straight Knife Cutter", "Cutting Machine", "Cutting Department", "Eastman", "Blue Streak II", "Running", "EMP-046", "Weekly", "8.0", "7.5", "0.5", "0.0", "93.8", "693", "0")
        ));

        repo.replaceAll("Machine_Maintenance", List.of(
            maint("MNT-001", "MC-004", "4-Thread Overlock #2", today, "Corrective", "Needle bar misalignment causing skipped stitches", "Replaced needle bar & calibrated looper timing", "EMP-091", "2.0", "1850", LocalDate.now().plusDays(15).toString(), "Completed")
        ));

        repo.replaceAll("Production_Downtime", List.of(
            down("DT-001", today, "MC-004", "Stitching Department", "PO-2026-003", "Mechanical Breakdown", "10:15", "12:15", "120", "45", "Looper timing & needle bar repair", "EMP-091")
        ));
    }

    private Map<String, String> mac(String id, String name, String type, String dept, String br, String mod, String st, String op, String sch, String sh, String oh, String ih, String bh, String ut, String out, String def) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Machine_ID", id); m.put("Machine_Name", name); m.put("Machine_Type", type); m.put("Department", dept);
        m.put("Brand", br); m.put("Model", mod); m.put("Purchase_Date", "2024-03-15"); m.put("Installation_Date", "2024-03-22");
        m.put("Machine_Status", st); m.put("Assigned_Operator_ID", op); m.put("Maintenance_Schedule", sch);
        m.put("Scheduled_Hours_Day", sh); m.put("Operating_Hours_Day", oh); m.put("Idle_Hours_Day", ih);
        m.put("Breakdown_Hours_Day", bh); m.put("Utilization_Pct", ut); m.put("Production_Output", out);
        m.put("Machine_Defects", def); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> maint(String id, String mid, String mn, String dt, String typ, String iss, String act, String tech, String dh, String cost, String due, String st) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Maintenance_ID", id); m.put("Machine_ID", mid); m.put("Machine_Name", mn); m.put("Maintenance_Date", dt);
        m.put("Maintenance_Type", typ); m.put("Issue_Reported", iss); m.put("Action_Taken", act);
        m.put("Technician_Name", tech); m.put("Downtime_Hours", dh); m.put("Maintenance_Cost_INR", cost);
        m.put("Next_Due_Date", due); m.put("Status", st); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> down(String id, String dt, String mid, String dept, String po, String cat, String st, String et, String dur, String loss, String rsn, String res) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Downtime_ID", id); m.put("Date", dt); m.put("Machine_ID", mid); m.put("Department", dept);
        m.put("Production_Order_ID", po); m.put("Downtime_Category", cat); m.put("Start_Time", st); m.put("End_Time", et);
        m.put("Duration_Minutes", dur); m.put("Production_Loss_Units", loss); m.put("Reason", rsn);
        m.put("Resolved_By", res); m.put("Record_Source", "DEMO");
        return m;
    }

    private void seedPayrollAndIncentives() {
        String month = LocalDate.now().toString().substring(0, 7);
        List<Map<String, String>> salaries = new ArrayList<>();
        List<Map<String, String>> incentives = new ArrayList<>();
        List<Map<String, String>> emps = repo.findAll("Employees");
        for (int i = 0; i < emps.size(); i++) {
            Map<String, String> e = emps.get(i);
            String empId = e.get("Employee_ID");
            String method = e.get("Employment_Type");
            double basic = Double.parseDouble(e.getOrDefault("Monthly_Salary", "0"));
            double daily = Double.parseDouble(e.getOrDefault("Daily_Wage", "0"));
            double pieceRate = Double.parseDouble(e.getOrDefault("Per_Piece_Rate", "0"));
            double hra = basic > 0 ? Math.round(basic * 0.25) : 0;
            double allow = basic > 0 ? 1200 : 600;
            int workDays = (i % 20 == 19) ? 23 : 26;
            double otHrs = (empId.equals("EMP-014") || i % 7 == 6) ? 16.0 : 4.0;
            double otPay = otHrs * 180.0; // configurable demo policy rate
            int acceptedPieces = method.contains("Piece") || method.equals("Hybrid") ? (empId.equals("EMP-014") ? 640 : 720 + (i % 8) * 25) : 0;
            double pieceEarn = acceptedPieces * pieceRate;
            double attInc = workDays >= 25 ? 1500 : 0;
            double prodInc = acceptedPieces >= 700 ? 1200 : 0;
            double qualInc = empId.equals("EMP-014") ? 0 : (acceptedPieces >= 700 ? 1500 : 500);
            double ded = (workDays < 25) ? 600 : 0;
            double earnedBase = method.equals("Daily Wage") ? (workDays * daily) : basic;
            double gross = earnedBase + hra + allow + otPay + pieceEarn + attInc + prodInc + qualInc;
            double net = Math.max(0, gross - ded);

            Map<String, String> sal = new LinkedHashMap<>();
            sal.put("Salary_ID", String.format("SAL-%03d", i + 1));
            sal.put("Pay_Month", month);
            sal.put("Employee_ID", empId);
            sal.put("Employee_Name", e.get("Employee_Name"));
            sal.put("Department", e.get("Department"));
            sal.put("Salary_Method", method);
            sal.put("Basic_Salary", String.format(Locale.US, "%.0f", earnedBase));
            sal.put("HRA", String.format(Locale.US, "%.0f", hra));
            sal.put("Allowances", String.format(Locale.US, "%.0f", allow));
            sal.put("Working_Days", String.valueOf(workDays));
            sal.put("Overtime_Hours", String.format(Locale.US, "%.1f", otHrs));
            sal.put("Overtime_Pay", String.format(Locale.US, "%.0f", otPay));
            sal.put("Accepted_Pieces", String.valueOf(acceptedPieces));
            sal.put("Piece_Earnings", String.format(Locale.US, "%.0f", pieceEarn));
            sal.put("Attendance_Incentive", String.format(Locale.US, "%.0f", attInc));
            sal.put("Production_Incentive", String.format(Locale.US, "%.0f", prodInc));
            sal.put("Quality_Incentive", String.format(Locale.US, "%.0f", qualInc));
            sal.put("Advance_Deduction", "0");
            sal.put("Loan_Deduction", "0");
            sal.put("Absence_Deduction", String.format(Locale.US, "%.0f", ded));
            sal.put("Other_Deductions", "0");
            sal.put("Gross_Salary", String.format(Locale.US, "%.0f", gross));
            sal.put("Net_Salary", String.format(Locale.US, "%.0f", net));
            sal.put("Payment_Status", "Calculated");
            sal.put("Record_Source", "DEMO");
            salaries.add(sal);

            if (i < 20) {
                Map<String, String> inc = new LinkedHashMap<>();
                inc.put("Incentive_ID", String.format("INC-%03d", i + 1));
                inc.put("Pay_Month", month);
                inc.put("Employee_ID", empId);
                inc.put("Employee_Name", e.get("Employee_Name"));
                inc.put("Department", e.get("Department"));
                inc.put("Accepted_Qty", String.valueOf(acceptedPieces));
                inc.put("FPY_Pct", empId.equals("EMP-014") ? "80.0" : "97.5");
                inc.put("Rework_Rate_Pct", empId.equals("EMP-014") ? "15.0" : "1.8");
                inc.put("Attendance_Pct", workDays >= 25 ? "96.2" : "88.5");
                inc.put("Target_Met", acceptedPieces >= 700 ? "Yes" : "No");
                inc.put("Production_Incentive", String.format(Locale.US, "%.0f", prodInc));
                inc.put("Quality_Incentive", String.format(Locale.US, "%.0f", qualInc));
                inc.put("Attendance_Incentive", String.format(Locale.US, "%.0f", attInc));
                inc.put("Total_Incentive", String.format(Locale.US, "%.0f", prodInc + qualInc + attInc));
                inc.put("Policy_Note", "Quality-linked incentive: requires FPY >= 94%");
                inc.put("Record_Source", "DEMO");
                incentives.add(inc);
            }
        }
        repo.replaceAll("Employee_Salary", salaries);
        repo.replaceAll("Employee_Incentives", incentives);
    }

    private void seedExportsInvoicesAndExpenses() {
        String today = LocalDate.now().toString();
        repo.replaceAll("Export_Orders", List.of(
            expOrd("EXP-2026-01", "Nordic Kids Living GmbH", "Germany", "Nordic Kids Indoor Play Tent", "Teepee 120x120x150cm, wooden poles, mesh window", "100% Organic Cotton Canvas 260 GSM", "120x120x150 cm", "300", "28.50", "EUR", "8550.00", LocalDate.now().minusDays(9).toString(), LocalDate.now().plusDays(11).toString(), "In Stitching", "In-Process Passed", "FSC Carton + EN-71 Warning Label", "Not Shipped", "Pending Lab Test Upload", "Pending EN-71 Part 1/2/3 Report"),
            expOrd("EXP-2026-02", "ScandiHome Textiles AB", "Sweden", "Custom Textile Playhouses", "Foldable indoor fabric playhouse", "Cotton Canvas + Ripstop Trim", "130x100x140 cm", "200", "34.00", "EUR", "6800.00", LocalDate.now().minusDays(18).toString(), LocalDate.now().plusDays(4).toString(), "Finishing & Packing", "Final QC Passed", "EU Polybag Warning + Batch Traceability", "Ready to Ship", "Verified (EN-71 & REACH)", "LAB-EU-2026-441")
        ));

        repo.replaceAll("Export_Documents", List.of(
            expDoc("EXD-001", "EXP-2026-02", "Commercial Invoice", "CI-EU-2026-02", today, "EU Customs / HS 6306", "Verified", "", "20 Cartons x 10 Units", "DHL-EU-99102", "Commercial invoice prepared"),
            expDoc("EXD-002", "EXP-2026-02", "EN-71 & REACH Compliance", "LAB-EU-2026-441", today, "EN 71-1/2/3 Toy Safety + REACH", "Verified", "", "20 Cartons", "DHL-EU-99102", "Test report attached for Swedish shipment")
        ));

        repo.replaceAll("Expenses", List.of(
            exp("EXN-001", today, "Fabric Purchases", "Oxford Cotton & Denim Rolls", "Warehouse", "Arvind Mills Textile Division", "360000", "NEFT", "AM-9921", "Arjun Mehta"),
            exp("EXN-002", today, "Electricity", "Factory Power & Steam Boiler", "Administration", "BSES Industrial Power", "94500", "Bank Transfer", "BSES-112", "Rajesh Verma"),
            exp("EXN-003", today, "Factory Rent", "Okhla Unit-II Monthly Lease", "Administration", "Okhla Industrial Estate", "185000", "NEFT", "RENT-NOV", "Rajesh Verma"),
            exp("EXN-004", today, "Machine Maintenance", "MC-004 Looper & Needle Bar Repair", "Maintenance", "In-House / Parts", "1850", "Cash", "MNT-001", "Vikram Malhotra")
        ));

        repo.replaceAll("Production_Costs", List.of(
            pcost("CST-001", "PO-2026-001", "PRD-SH01", "Classic Oxford Formal Shirt", "1000", "353700", "362400", "115000", "18000", "42000", "420", "1980", "539800", "539.80", "620.00", "80200", "12.9"),
            pcost("CST-002", "PO-2026-005", "PRD-TN01", "Nordic Kids Indoor Play Tent", "300", "477000", "485000", "68000", "12000", "28000", "0", "5250", "598250", "1994.17", "2565.00", "171750", "22.3")
        ));
    }

    private Map<String, String> expOrd(String id, String comp, String ctry, String p, String spec, String fab, String sz, String qty, String up, String cur, String tot, String od, String dl, String ps, String is, String pkg, String ss, String chk, String ref) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Export_Order_ID", id); m.put("Customer_Company", comp); m.put("Destination_Country", ctry);
        m.put("Product_Name", p); m.put("Product_Specifications", spec); m.put("Fabric_Composition", fab);
        m.put("Size_Specifications", sz); m.put("Quantity", qty); m.put("Unit_Price", up); m.put("Currency", cur);
        m.put("Total_Value", tot); m.put("Order_Date", od); m.put("Delivery_Deadline", dl);
        m.put("Production_Status", ps); m.put("Inspection_Status", is); m.put("Packaging_Requirements", pkg);
        m.put("Shipping_Status", ss); m.put("Compliance_Checklist_Status", chk);
        m.put("Safety_Test_Report_Ref", ref); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> expDoc(String id, String eoid, String typ, String num, String dt, String std, String ver, String path, String ctn, String trk, String notes) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Export_Doc_ID", id); m.put("Export_Order_ID", eoid); m.put("Document_Type", typ);
        m.put("Document_Number", num); m.put("Issue_Date", dt); m.put("Compliance_Standard", std);
        m.put("Verification_Status", ver); m.put("Attachment_Path", path); m.put("Carton_Details", ctn);
        m.put("Tracking_Number", trk); m.put("Notes", notes); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> exp(String id, String dt, String cat, String desc, String dept, String vend, String amt, String mode, String ref, String app) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Expense_ID", id); m.put("Expense_Date", dt); m.put("Category", cat); m.put("Description", desc);
        m.put("Department", dept); m.put("Vendor_Name", vend); m.put("Amount_INR", amt); m.put("Payment_Mode", mode);
        m.put("Invoice_Ref", ref); m.put("Approved_By", app); m.put("Record_Source", "DEMO");
        return m;
    }

    private Map<String, String> pcost(String id, String po, String pcode, String p, String qty, String est, String act, String lab, String mac, String ovh, String rew, String wst, String tot, String cpg, String sp, String gp, String pm) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Cost_ID", id); m.put("Production_Order_ID", po); m.put("Product_Code", pcode); m.put("Product_Name", p);
        m.put("Total_Qty", qty); m.put("Estimated_Material_Cost", est); m.put("Actual_Material_Cost", act);
        m.put("Labour_Cost", lab); m.put("Machine_Cost", mac); m.put("Overhead_Cost", ovh); m.put("Rework_Cost", rew);
        m.put("Wastage_Cost", wst); m.put("Total_Manufacturing_Cost", tot); m.put("Cost_Per_Garment", cpg);
        m.put("Selling_Price_Per_Unit", sp); m.put("Gross_Profit", gp); m.put("Profit_Margin_Pct", pm);
        m.put("Record_Source", "DEMO");
        return m;
    }
}
