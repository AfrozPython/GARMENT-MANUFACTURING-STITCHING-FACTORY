package com.stitchnexus.erp.service;

import com.stitchnexus.erp.storage.DataRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class PayrollFinanceService {

    private final DataRepository repo;
    private final SettingsService settings;
    private final AuditLogService audit;

    public PayrollFinanceService(DataRepository repo, SettingsService settings, AuditLogService audit) {
        this.repo = repo;
        this.settings = settings;
        this.audit = audit;
    }

    /**
     * Live interactive payroll calculator supporting all 8 salary structures
     * and quality-linked incentives (never rewarding raw production alone).
     */
    public Map<String, Object> calculateEmployeeSalary(Map<String, Object> req, boolean saveRecord, String actorRole, String actorUser) {
        String empId = String.valueOf(req.getOrDefault("employeeId", ""));
        String payMonth = String.valueOf(req.getOrDefault("payMonth", LocalDate.now().toString().substring(0, 7)));
        String method = String.valueOf(req.getOrDefault("salaryMethod", "Hybrid"));

        Map<String, String> emp = repo.findById("Employees", empId).orElse(Collections.emptyMap());
        String empName = emp.getOrDefault("Employee_Name", String.valueOf(req.getOrDefault("employeeName", empId)));
        String dept = emp.getOrDefault("Department", String.valueOf(req.getOrDefault("department", "")));

        double basic = toDouble(req.getOrDefault("basicSalary", emp.getOrDefault("Monthly_Salary", "0")));
        double hra = toDouble(req.getOrDefault("hra", basic > 0 ? Math.round(basic * 0.25) : 0));
        double allowances = toDouble(req.getOrDefault("allowances", 1200));
        double workingDays = toDouble(req.getOrDefault("workingDays", 26));
        double dailyWage = toDouble(req.getOrDefault("dailyWage", emp.getOrDefault("Daily_Wage", "600")));
        double workingHours = toDouble(req.getOrDefault("workingHours", workingDays * 8));
        double hourlyRate = toDouble(req.getOrDefault("hourlyRate", emp.getOrDefault("Hourly_Rate", "90")));
        double overtimeHours = toDouble(req.getOrDefault("overtimeHours", 0));
        double otRate = toDouble(req.getOrDefault("overtimeRate", hourlyRate * ((Number) settings.getConfig().getOrDefault("overtimeMultiplier", 2.0)).doubleValue()));
        int acceptedPieces = (int) Math.round(toDouble(req.getOrDefault("acceptedPieces", 0)));
        double pieceRate = toDouble(req.getOrDefault("pieceRate", emp.getOrDefault("Per_Piece_Rate", "20")));
        double fpyPct = toDouble(req.getOrDefault("fpyPct", 96.0));
        double reworkRatePct = toDouble(req.getOrDefault("reworkRatePct", 2.0));

        double advDed = toDouble(req.getOrDefault("advanceDeduction", 0));
        double loanDed = toDouble(req.getOrDefault("loanDeduction", 0));
        double absDed = toDouble(req.getOrDefault("absenceDeduction", 0));
        double otherDed = toDouble(req.getOrDefault("otherDeductions", 0));

        double baseEarnings;
        switch (method) {
            case "Fixed Monthly Salary", "Monthly" -> baseEarnings = basic;
            case "Daily Wage" -> baseEarnings = workingDays * dailyWage;
            case "Hourly Wage" -> baseEarnings = workingHours * hourlyRate;
            case "Piece-Rate Salary", "Piece-Rate" -> baseEarnings = 0; // driven by accepted pieces
            default -> baseEarnings = basic; // Hybrid / Incentive models
        }

        double pieceEarnings = acceptedPieces * pieceRate;
        double overtimePay = overtimeHours * otRate;

        // Quality-linked incentive: never rewards raw quantity if FPY < configured minimum
        double minFpy = ((Number) settings.getConfig().getOrDefault("qualityIncentiveMinFpyPct", 94.0)).doubleValue();
        int minAttDays = ((Number) settings.getConfig().getOrDefault("attendanceIncentiveMinDays", 25)).intValue();
        double attIncAmt = ((Number) settings.getConfig().getOrDefault("attendanceIncentiveAmountInr", 1500.0)).doubleValue();

        double attendanceIncentive = workingDays >= minAttDays ? attIncAmt : 0.0;
        boolean qualityQualified = fpyPct >= minFpy && reworkRatePct <= 5.0;
        double productionIncentive = (acceptedPieces >= 600 && qualityQualified) ? 1200.0 : 0.0;
        double qualityIncentive = qualityQualified ? Math.round((pieceEarnings + baseEarnings) * 0.08) : 0.0;

        double gross = baseEarnings + hra + allowances + pieceEarnings + overtimePay
                + attendanceIncentive + productionIncentive + qualityIncentive;
        double totalDeductions = advDed + loanDed + absDed + otherDed;
        double net = Math.max(0.0, gross - totalDeductions);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("employeeId", empId);
        result.put("employeeName", empName);
        result.put("department", dept);
        result.put("payMonth", payMonth);
        result.put("salaryMethod", method);
        result.put("baseEarnings", Math.round(baseEarnings));
        result.put("hra", Math.round(hra));
        result.put("allowances", Math.round(allowances));
        result.put("pieceEarnings", Math.round(pieceEarnings));
        result.put("overtimePay", Math.round(overtimePay));
        result.put("attendanceIncentive", Math.round(attendanceIncentive));
        result.put("productionIncentive", Math.round(productionIncentive));
        result.put("qualityIncentive", Math.round(qualityIncentive));
        result.put("qualityQualified", qualityQualified);
        result.put("grossSalary", Math.round(gross));
        result.put("totalDeductions", Math.round(totalDeductions));
        result.put("netSalary", Math.round(net));
        result.put("policyNote", settings.getConfig().get("payrollPolicyNote"));

        if (saveRecord && !empId.isBlank()) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("Salary_ID", repo.nextId("Employee_Salary", "SAL"));
            row.put("Pay_Month", payMonth);
            row.put("Employee_ID", empId);
            row.put("Employee_Name", empName);
            row.put("Department", dept);
            row.put("Salary_Method", method);
            row.put("Basic_Salary", NumUtil.fmt0(baseEarnings));
            row.put("HRA", NumUtil.fmt0(hra));
            row.put("Allowances", NumUtil.fmt0(allowances));
            row.put("Working_Days", NumUtil.fmt0(workingDays));
            row.put("Overtime_Hours", NumUtil.fmt1(overtimeHours));
            row.put("Overtime_Pay", NumUtil.fmt0(overtimePay));
            row.put("Accepted_Pieces", String.valueOf(acceptedPieces));
            row.put("Piece_Earnings", NumUtil.fmt0(pieceEarnings));
            row.put("Attendance_Incentive", NumUtil.fmt0(attendanceIncentive));
            row.put("Production_Incentive", NumUtil.fmt0(productionIncentive));
            row.put("Quality_Incentive", NumUtil.fmt0(qualityIncentive));
            row.put("Advance_Deduction", NumUtil.fmt0(advDed));
            row.put("Loan_Deduction", NumUtil.fmt0(loanDed));
            row.put("Absence_Deduction", NumUtil.fmt0(absDed));
            row.put("Other_Deductions", NumUtil.fmt0(otherDed));
            row.put("Gross_Salary", NumUtil.fmt0(gross));
            row.put("Net_Salary", NumUtil.fmt0(net));
            row.put("Payment_Status", "Approved");
            repo.append("Employee_Salary", row);
            audit.log(actorRole, actorUser, "PAYROLL", "CALCULATE_SAVE", empId, "Saved payroll net INR " + NumUtil.fmt0(net));
        }
        return result;
    }

    public Map<String, Object> getFinancialSummary() {
        List<Map<String, String>> expenses = repo.findAll("Expenses");
        List<Map<String, String>> salaries = repo.findAll("Employee_Salary");
        List<Map<String, String>> costs = repo.findAll("Production_Costs");
        List<Map<String, String>> rework = repo.findAll("Rework_Records");
        List<Map<String, String>> wastage = repo.findAll("Wastage_Records");

        double totalExpenses = expenses.stream().mapToDouble(r -> NumUtil.d(r.get("Amount_INR"))).sum();
        double totalPayroll = salaries.stream().mapToDouble(r -> NumUtil.d(r.get("Net_Salary"))).sum();
        double totalReworkCost = rework.stream().mapToDouble(r -> NumUtil.d(r.get("Additional_Cost_INR"))).sum();
        double totalWastageCost = wastage.stream().mapToDouble(r -> NumUtil.d(r.get("Estimated_Loss_INR"))).sum();
        double totalMfgCost = costs.stream().mapToDouble(r -> NumUtil.d(r.get("Total_Manufacturing_Cost"))).sum();
        double totalGrossProfit = costs.stream().mapToDouble(r -> NumUtil.d(r.get("Gross_Profit"))).sum();
        int totalUnits = costs.stream().mapToInt(r -> NumUtil.i(r.get("Total_Qty"))).sum();

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalExpensesInr", Math.round(totalExpenses));
        out.put("totalMonthlyPayrollInr", Math.round(totalPayroll));
        out.put("totalReworkCostInr", Math.round(totalReworkCost));
        out.put("totalWastageCostInr", Math.round(totalWastageCost));
        out.put("totalManufacturingCostInr", Math.round(totalMfgCost));
        out.put("avgCostPerGarmentInr", totalUnits > 0 ? Math.round((totalMfgCost / totalUnits) * 100.0) / 100.0 : 0.0);
        out.put("grossProfitInr", Math.round(totalGrossProfit));
        out.put("netProfitEstimateInr", Math.round(totalGrossProfit - totalReworkCost - totalWastageCost));
        return out;
    }

    private double toDouble(Object v) {
        if (v == null) return 0.0;
        if (v instanceof Number n) return n.doubleValue();
        return NumUtil.d(String.valueOf(v));
    }
}
