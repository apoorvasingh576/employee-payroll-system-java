package payroll.service;

import payroll.model.Employee;
import payroll.model.Manager;

/**
 * Immutable value object holding the complete monthly salary breakdown for an employee.
 * Centralises extraction from polymorphic {@link Employee} instances for payslips and reports.
 */
public final class SalaryBreakdown {

    private final double basicPay;
    private final double hra;
    private final double da;
    private final double managementAllowance;
    private final double performanceBonus;
    private final double grossSalary;
    private final double pfDeduction;
    private final double professionalTax;
    private final double incomeTax;
    private final double totalDeductions;
    private final double netSalary;

    private SalaryBreakdown(
            double basicPay,
            double hra,
            double da,
            double managementAllowance,
            double performanceBonus,
            double grossSalary,
            double pfDeduction,
            double professionalTax,
            double incomeTax,
            double totalDeductions,
            double netSalary) {
        this.basicPay = basicPay;
        this.hra = hra;
        this.da = da;
        this.managementAllowance = managementAllowance;
        this.performanceBonus = performanceBonus;
        this.grossSalary = grossSalary;
        this.pfDeduction = pfDeduction;
        this.professionalTax = professionalTax;
        this.incomeTax = incomeTax;
        this.totalDeductions = totalDeductions;
        this.netSalary = netSalary;
    }

    /**
     * Computes a {@link SalaryBreakdown} from any {@link Employee} subtype via runtime polymorphism.
     */
    public static SalaryBreakdown fromEmployee(Employee employee) {
        double basic = employee.calculateBasic();
        double hra = employee.calculateHRA();
        double da = employee.calculateDA();
        double mgmtAllowance = 0.0;
        double bonus = 0.0;

        if (employee instanceof Manager manager) {
            mgmtAllowance = manager.getManagementAllowance();
            bonus = manager.getPerformanceBonus();
        }

        double gross = employee.calculateGrossSalary();
        double pf = employee.calculatePF();
        double profTax = employee.calculateProfessionalTax();
        double incTax = employee.calculateIncomeTax();
        double totalDed = employee.calculateTotalDeductions();
        double net = employee.calculateNetSalary();

        return new SalaryBreakdown(
                basic,
                hra,
                da,
                mgmtAllowance,
                bonus,
                gross,
                pf,
                profTax,
                incTax,
                totalDed,
                net);
    }

    public double getBasicPay() {
        return basicPay;
    }

    public double getHra() {
        return hra;
    }

    public double getDa() {
        return da;
    }

    public double getManagementAllowance() {
        return managementAllowance;
    }

    public double getPerformanceBonus() {
        return performanceBonus;
    }

    public double getGrossSalary() {
        return grossSalary;
    }

    public double getPfDeduction() {
        return pfDeduction;
    }

    public double getProfessionalTax() {
        return professionalTax;
    }

    public double getIncomeTax() {
        return incomeTax;
    }

    public double getTotalDeductions() {
        return totalDeductions;
    }

    public double getNetSalary() {
        return netSalary;
    }
}
