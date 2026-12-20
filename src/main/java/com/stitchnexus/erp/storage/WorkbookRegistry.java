package com.stitchnexus.erp.storage;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of all 40 permanent Excel workbooks and 18 subdirectories under STITCH_NEXUS_DATA/.
 */
public final class WorkbookRegistry {

    public static final List<String> DATA_SUBDIRECTORIES = List.of(
        "Employees", "Attendance", "Production", "Products", "Fabric",
        "Inventory", "Quality", "Machines", "Payroll", "Customers",
        "Suppliers", "Export", "Invoices", "Reports", "Backups",
        "Uploads", "Defect_Images", "Logs"
    );

    public record WorkbookSpec(String key, String fileName, String subDir, String idColumn, List<String> columns) {}

    private static final Map<String, WorkbookSpec> SPECS = new LinkedHashMap<>();

    static {
        reg("Employees", "Employees.xlsx", "Employees", "Employee_ID", List.of(
            "Employee_ID", "Employee_Name", "Photograph", "Phone_Number", "Address",
            "Joining_Date", "Department", "Designation", "Skill_Category", "Experience_Years",
            "Employment_Type", "Monthly_Salary", "Daily_Wage", "Per_Piece_Rate", "Hourly_Rate",
            "Bank_Details", "Emergency_Contact", "Employee_Status", "Record_Source", "Created_At", "Updated_At"
        ));
        reg("Employee_Attendance", "Employee_Attendance.xlsx", "Attendance", "Attendance_ID", List.of(
            "Attendance_ID", "Employee_ID", "Employee_Name", "Department", "Date", "Shift",
            "In_Time", "Out_Time", "Total_Working_Hours", "Break_Duration_Mins", "Overtime_Hours",
            "Attendance_Status", "Late_Arrival", "Early_Departure", "Approved_Leave", "Absence_Reason",
            "Record_Source", "Created_At"
        ));
        reg("Employee_Shift_Records", "Employee_Shift_Records.xlsx", "Attendance", "Shift_Record_ID", List.of(
            "Shift_Record_ID", "Shift_Name", "Start_Time", "End_Time", "Break_Minutes",
            "Employee_ID", "Employee_Name", "Department", "Effective_Date", "Shift_Status",
            "Record_Source", "Created_At"
        ));
        reg("Employee_Production", "Employee_Production.xlsx", "Production", "Emp_Prod_ID", List.of(
            "Emp_Prod_ID", "Date", "Employee_ID", "Employee_Name", "Department",
            "Production_Order_ID", "Batch_ID", "Product_Name", "Operation",
            "Assigned_Qty", "Completed_Qty", "Accepted_Qty", "Rejected_Qty", "Rework_Qty",
            "Standard_Minutes", "Actual_Minutes", "Efficiency_Pct", "Quality_Score",
            "Record_Source", "Created_At"
        ));
        reg("Employee_Salary", "Employee_Salary.xlsx", "Payroll", "Salary_ID", List.of(
            "Salary_ID", "Pay_Month", "Employee_ID", "Employee_Name", "Department", "Salary_Method",
            "Basic_Salary", "HRA", "Allowances", "Working_Days", "Overtime_Hours", "Overtime_Pay",
            "Accepted_Pieces", "Piece_Earnings", "Attendance_Incentive", "Production_Incentive",
            "Quality_Incentive", "Advance_Deduction", "Loan_Deduction", "Absence_Deduction",
            "Other_Deductions", "Gross_Salary", "Net_Salary", "Payment_Status", "Record_Source", "Created_At"
        ));
        reg("Employee_Incentives", "Employee_Incentives.xlsx", "Payroll", "Incentive_ID", List.of(
            "Incentive_ID", "Pay_Month", "Employee_ID", "Employee_Name", "Department",
            "Accepted_Qty", "FPY_Pct", "Rework_Rate_Pct", "Attendance_Pct", "Target_Met",
            "Production_Incentive", "Quality_Incentive", "Attendance_Incentive", "Total_Incentive",
            "Policy_Note", "Record_Source", "Created_At"
        ));
        reg("Products", "Products.xlsx", "Products", "Product_Code", List.of(
            "Product_Code", "Product_Name", "Product_Category", "Sub_Category", "Fabric_Type",
            "Design_Spec", "Standard_SMV", "Base_Price_INR", "Export_Eligible", "Product_Photo",
            "Description", "Status", "Record_Source", "Created_At"
        ));
        reg("Product_Size_Variants", "Product_Size_Variants.xlsx", "Products", "Variant_ID", List.of(
            "Variant_ID", "Product_Code", "Product_Name", "Size", "Colour",
            "Chest_Waist_Spec", "Length_Spec", "Fabric_Consumption_M", "Thread_Consumption_M",
            "SKU_Barcode", "Record_Source", "Created_At"
        ));
        reg("Product_BOM", "Product_BOM.xlsx", "Products", "BOM_ID", List.of(
            "BOM_ID", "Product_Code", "Product_Name", "Component_Category", "Material_Name",
            "Standard_Qty_Per_Unit", "Unit", "Unit_Cost_INR", "Standard_Material_Cost",
            "Allowance_Pct", "Supplier_ID", "Record_Source", "Created_At"
        ));
        reg("Fabric_Master", "Fabric_Master.xlsx", "Fabric", "Fabric_ID", List.of(
            "Fabric_ID", "Fabric_Name", "Supplier_ID", "Supplier_Name", "Material_Type",
            "Colour", "GSM", "Width_Inches", "Roll_Number", "Length_Meters", "Unit",
            "Purchase_Rate_INR", "Available_Quantity", "Storage_Location", "Quality_Status",
            "Record_Source", "Created_At"
        ));
        reg("Fabric_Inventory", "Fabric_Inventory.xlsx", "Inventory", "Inventory_ID", List.of(
            "Inventory_ID", "Fabric_ID", "Fabric_Name", "Material_Type", "Colour",
            "Opening_Stock", "Purchased_Fabric", "Issued_To_Production", "Consumed_Fabric",
            "Returned_Fabric", "Rejected_Fabric", "Wasted_Fabric", "Closing_Stock",
            "Reorder_Level", "Updated_At", "Record_Source"
        ));
        reg("Fabric_Purchases", "Fabric_Purchases.xlsx", "Fabric", "Purchase_ID", List.of(
            "Purchase_ID", "Purchase_Date", "Supplier_ID", "Supplier_Name", "Fabric_ID",
            "Fabric_Name", "Roll_Count", "Quantity_Meters", "Rate_Per_Meter", "Total_Amount_INR",
            "Invoice_Number", "Inspection_Status", "Payment_Status", "Record_Source", "Created_At"
        ));
        reg("Fabric_Consumption", "Fabric_Consumption.xlsx", "Fabric", "Consumption_ID", List.of(
            "Consumption_ID", "Date", "Production_Order_ID", "Batch_ID", "Product_Code",
            "Fabric_ID", "Fabric_Name", "Issued_Meters", "Consumed_Meters", "Wasted_Meters",
            "Returned_Meters", "Garments_Produced", "Consumption_Per_Garment", "BOM_Standard_Per_Garment",
            "Wastage_Pct", "Variance_Flag", "Remarks", "Record_Source", "Created_At"
        ));
        reg("Production_Orders", "Production_Orders.xlsx", "Production", "Production_Order_ID", List.of(
            "Production_Order_ID", "Customer_Name", "Customer_Order_Number", "Product_Category",
            "Product_Name", "Product_Code", "Product_Photograph", "Fabric_Type", "Fabric_Colour",
            "Design", "Size_Breakdown", "Total_Order_Qty", "Completed_Qty", "Order_Date",
            "Production_Start_Date", "Expected_Completion_Date", "Actual_Completion_Date",
            "Priority", "Production_Manager", "Production_Status", "Order_Market_Type",
            "Delay_Risk_Flag", "Record_Source", "Created_At"
        ));
        reg("Production_Batches", "Production_Batches.xlsx", "Production", "Batch_ID", List.of(
            "Batch_ID", "Production_Order_ID", "Product_Code", "Product_Name", "Size", "Colour",
            "Batch_Qty", "Completed_Qty", "Rejected_Qty", "Rework_Qty", "Current_Stage",
            "Assigned_Department", "Assigned_Supervisor", "Batch_Status", "Start_Date",
            "Target_Date", "Record_Source", "Created_At"
        ));
        reg("Production_Stages", "Production_Stages.xlsx", "Production", "Stage_Record_ID", List.of(
            "Stage_Record_ID", "Stage_Sequence", "Stage_Name", "Production_Order_ID", "Batch_ID",
            "Department", "Assigned_Employee", "Planned_Qty", "Completed_Qty", "Rejected_Qty",
            "Rework_Qty", "Start_Time", "End_Time", "Standard_Time_Mins", "Actual_Time_Mins",
            "Delay_Reason", "Stage_Status", "Record_Source", "Created_At"
        ));
        reg("Cutting_Records", "Cutting_Records.xlsx", "Production", "Cutting_ID", List.of(
            "Cutting_ID", "Date", "Production_Order_ID", "Batch_ID", "Product_Name",
            "Fabric_ID", "Size", "Layer_Count", "Planned_Cut_Qty", "Actual_Cut_Qty",
            "Rejected_Cut_Qty", "Fabric_Issued_M", "Fabric_Used_M", "Cutting_Waste_M",
            "Cutter_Employee_ID", "QC_Status", "Record_Source", "Created_At"
        ));
        reg("Stitching_Records", "Stitching_Records.xlsx", "Production", "Stitching_Record_ID", List.of(
            "Stitching_Record_ID", "Date", "Shift", "Employee_ID", "Employee_Name", "Department",
            "Production_Order_ID", "Batch_ID", "Product_Type", "Garment_Style", "Size",
            "Assigned_Qty", "Completed_Qty", "Accepted_Qty", "Rejected_Qty", "Rework_Qty",
            "Standard_Time_Per_Piece", "Actual_Time_Per_Piece", "Machine_ID", "Stitching_Operation",
            "Thread_Type", "Standard_Stitch_Count", "Actual_Stitch_Count", "Excess_Stitch_Pct",
            "Excess_Stitch_Flag", "Defect_Category", "Supervisor_ID", "Remarks",
            "Record_Source", "Created_At"
        ));
        reg("Machine_Records", "Machine_Records.xlsx", "Machines", "Machine_ID", List.of(
            "Machine_ID", "Machine_Name", "Machine_Type", "Department", "Brand", "Model",
            "Purchase_Date", "Installation_Date", "Machine_Status", "Assigned_Operator_ID",
            "Maintenance_Schedule", "Scheduled_Hours_Day", "Operating_Hours_Day", "Idle_Hours_Day",
            "Breakdown_Hours_Day", "Utilization_Pct", "Production_Output", "Machine_Defects",
            "Record_Source", "Created_At"
        ));
        reg("Machine_Maintenance", "Machine_Maintenance.xlsx", "Machines", "Maintenance_ID", List.of(
            "Maintenance_ID", "Machine_ID", "Machine_Name", "Maintenance_Date", "Maintenance_Type",
            "Issue_Reported", "Action_Taken", "Technician_Name", "Downtime_Hours",
            "Maintenance_Cost_INR", "Next_Due_Date", "Status", "Record_Source", "Created_At"
        ));
        reg("Quality_Inspection", "Quality_Inspection.xlsx", "Quality", "Inspection_ID", List.of(
            "Inspection_ID", "Inspection_Stage", "Production_Order_ID", "Batch_ID", "Product_Name",
            "Employee_ID", "Operation", "Inspector_ID", "Inspector_Name", "Inspection_Date",
            "Inspected_Qty", "Accepted_Qty", "Rejected_Qty", "Rework_Qty", "Defect_Type",
            "Defect_Severity", "Defect_Photograph", "Rework_Required", "Corrective_Action",
            "FPY_Pct", "Approval_Status", "Record_Source", "Created_At"
        ));
        reg("Defect_Records", "Defect_Records.xlsx", "Quality", "Defect_ID", List.of(
            "Defect_ID", "Inspection_ID", "Date", "Production_Order_ID", "Batch_ID",
            "Product_Name", "Operation", "Employee_ID", "Machine_ID", "Defect_Category",
            "Defect_Source", "Defect_Count", "Severity", "Defect_Photograph", "Notes",
            "Record_Source", "Created_At"
        ));
        reg("Rework_Records", "Rework_Records.xlsx", "Quality", "Rework_ID", List.of(
            "Rework_ID", "Original_Batch_ID", "Production_Order_ID", "Product_Name", "Defect_Type",
            "Root_Cause_Type", "Responsible_Operation", "Original_Employee_ID", "Rework_Employee_ID",
            "Rework_Start_Time", "Rework_Completion_Time", "Rework_Qty", "Material_Used",
            "Additional_Cost_INR", "Final_Inspection_Result", "Repeat_Defect_Flag",
            "Record_Source", "Created_At"
        ));
        reg("Wastage_Records", "Wastage_Records.xlsx", "Quality", "Wastage_ID", List.of(
            "Wastage_ID", "Date", "Production_Order_ID", "Batch_ID", "Fabric_ID", "Fabric_Name",
            "Stage", "Wastage_Type", "Issued_Qty_M", "Wasted_Qty_M", "Wastage_Pct",
            "Estimated_Loss_INR", "Cause_Analysis", "Record_Source", "Created_At"
        ));
        reg("Finishing_Records", "Finishing_Records.xlsx", "Production", "Finishing_ID", List.of(
            "Finishing_ID", "Date", "Production_Order_ID", "Batch_ID", "Product_Name",
            "Employee_ID", "Thread_Trimming_Qty", "Button_Inspection_OK", "Zipper_Inspection_OK",
            "Ironing_Qty", "Measurement_Check_OK", "Final_Appearance_OK", "Labelling_Qty",
            "Rejected_Qty", "Supervisor_ID", "Status", "Record_Source", "Created_At"
        ));
        reg("Packing_Records", "Packing_Records.xlsx", "Production", "Packing_ID", List.of(
            "Packing_ID", "Production_Order_ID", "Batch_ID", "Product_Name", "Size", "Colour",
            "Packing_Qty", "Carton_Number", "Carton_Weight_KG", "Packaging_Type", "Barcode",
            "Packing_Employee_ID", "Packing_Date", "Status", "Record_Source", "Created_At"
        ));
        reg("Customer_Orders", "Customer_Orders.xlsx", "Customers", "Customer_Order_ID", List.of(
            "Customer_Order_ID", "Customer_ID", "Customer_Name", "Order_Date", "Delivery_Deadline",
            "Product_Code", "Product_Name", "Quantity", "Unit_Price", "Currency", "Total_Value",
            "Market_Type", "Order_Status", "Production_Order_ID", "Record_Source", "Created_At"
        ));
        reg("Customers", "Customers.xlsx", "Customers", "Customer_ID", List.of(
            "Customer_ID", "Company_Name", "Contact_Person", "Phone", "Email", "Address",
            "Country", "Customer_Category", "GST_VAT_Details", "Payment_Terms",
            "Total_Orders", "Status", "Record_Source", "Created_At"
        ));
        reg("Suppliers", "Suppliers.xlsx", "Suppliers", "Supplier_ID", List.of(
            "Supplier_ID", "Supplier_Company", "Fabric_Categories", "Contact_Person", "Phone",
            "Email", "Address", "GST_Number", "Payment_Terms", "Quality_Score",
            "On_Time_Delivery_Pct", "Total_Purchases_INR", "Status", "Record_Source", "Created_At"
        ));
        reg("Sales_Invoices", "Sales_Invoices.xlsx", "Invoices", "Invoice_ID", List.of(
            "Invoice_ID", "Invoice_Number", "Invoice_Date", "Customer_ID", "Customer_Name",
            "Order_Number", "Subtotal", "Tax_GST_VAT", "Total_Amount", "Currency",
            "Due_Date", "Payment_Status", "Record_Source", "Created_At"
        ));
        reg("Payments", "Payments.xlsx", "Invoices", "Payment_ID", List.of(
            "Payment_ID", "Payment_Date", "Reference_Type", "Reference_ID", "Party_Name",
            "Amount", "Currency", "Payment_Mode", "Transaction_Ref", "Status",
            "Record_Source", "Created_At"
        ));
        reg("Export_Orders", "Export_Orders.xlsx", "Export", "Export_Order_ID", List.of(
            "Export_Order_ID", "Customer_Company", "Destination_Country", "Product_Name",
            "Product_Specifications", "Fabric_Composition", "Size_Specifications", "Quantity",
            "Unit_Price", "Currency", "Total_Value", "Order_Date", "Delivery_Deadline",
            "Production_Status", "Inspection_Status", "Packaging_Requirements",
            "Shipping_Status", "Compliance_Checklist_Status", "Safety_Test_Report_Ref",
            "Record_Source", "Created_At"
        ));
        reg("Export_Documents", "Export_Documents.xlsx", "Export", "Export_Doc_ID", List.of(
            "Export_Doc_ID", "Export_Order_ID", "Document_Type", "Document_Number",
            "Issue_Date", "Compliance_Standard", "Verification_Status", "Attachment_Path",
            "Carton_Details", "Tracking_Number", "Notes", "Record_Source", "Created_At"
        ));
        reg("Expenses", "Expenses.xlsx", "Invoices", "Expense_ID", List.of(
            "Expense_ID", "Expense_Date", "Category", "Description", "Department",
            "Vendor_Name", "Amount_INR", "Payment_Mode", "Invoice_Ref", "Approved_By",
            "Record_Source", "Created_At"
        ));
        reg("Production_Costs", "Production_Costs.xlsx", "Production", "Cost_ID", List.of(
            "Cost_ID", "Production_Order_ID", "Product_Code", "Product_Name", "Total_Qty",
            "Estimated_Material_Cost", "Actual_Material_Cost", "Labour_Cost", "Machine_Cost",
            "Overhead_Cost", "Rework_Cost", "Wastage_Cost", "Total_Manufacturing_Cost",
            "Cost_Per_Garment", "Selling_Price_Per_Unit", "Gross_Profit", "Profit_Margin_Pct",
            "Record_Source", "Created_At"
        ));
        reg("Dispatch_Records", "Dispatch_Records.xlsx", "Production", "Dispatch_ID", List.of(
            "Dispatch_ID", "Customer_Name", "Order_Number", "Product_Name", "Finished_Qty",
            "Carton_Count", "Dispatch_Date", "Transport_Details", "Destination_Country",
            "Delivery_Deadline", "Actual_Delivery_Date", "On_Time_Flag", "Dispatch_Status",
            "Shipping_Documents", "Record_Source", "Created_At"
        ));
        reg("Customer_Complaints", "Customer_Complaints.xlsx", "Customers", "Complaint_ID", List.of(
            "Complaint_ID", "Complaint_Date", "Customer_ID", "Customer_Name", "Order_Number",
            "Product_Name", "Defect_Description", "Affected_Qty", "Severity",
            "Root_Cause", "Resolution_Action", "Status", "Record_Source", "Created_At"
        ));
        reg("Production_Downtime", "Production_Downtime.xlsx", "Machines", "Downtime_ID", List.of(
            "Downtime_ID", "Date", "Machine_ID", "Department", "Production_Order_ID",
            "Downtime_Category", "Start_Time", "End_Time", "Duration_Minutes",
            "Production_Loss_Units", "Reason", "Resolved_By", "Record_Source", "Created_At"
        ));
        reg("Audit_Logs", "Audit_Logs.xlsx", "Logs", "Audit_ID", List.of(
            "Audit_ID", "Timestamp", "User_Role", "Username", "Module", "Action",
            "Target_ID", "Summary", "IP_Address"
        ));
        reg("AI_Analytics_Data", "AI_Analytics_Data.xlsx", "Reports", "AI_Record_ID", List.of(
            "AI_Record_ID", "Generated_At", "Module_Code", "Module_Name", "Target_Entity_ID",
            "Target_Entity_Name", "Prediction_Summary", "Risk_Score", "Confidence_Level",
            "Model_Version", "Supporting_Factors", "Recommended_Action", "Status"
        ));
    }

    private static void reg(String key, String fileName, String subDir, String idCol, List<String> cols) {
        SPECS.put(key, new WorkbookSpec(key, fileName, subDir, idCol, cols));
    }

    private WorkbookRegistry() {}

    public static Map<String, WorkbookSpec> all() {
        return Collections.unmodifiableMap(SPECS);
    }

    public static WorkbookSpec get(String key) {
        WorkbookSpec spec = SPECS.get(key);
        if (spec == null) {
            throw new IllegalArgumentException("Unknown workbook key: " + key);
        }
        return spec;
    }
}
