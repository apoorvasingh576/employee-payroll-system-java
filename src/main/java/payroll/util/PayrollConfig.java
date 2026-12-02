package payroll.util;

/**
 * Centralised configuration constants and simplified academic tax rules
 * for the Employee Payroll System.
 *
 * <p>Note: All percentages, thresholds, and income tax slabs defined here are
 * simplified demonstration values for the 1BCS302 micro project and do not
 * represent actual statutory tax rules.</p>
 */
public final class PayrollConfig {

    public static final String COMPANY_NAME = "Aurora Infotech Pvt. Ltd.";
    public static final String SYSTEM_SUBTITLE = "Employee Payroll System (1BCS302 Micro Project)";
    public static final String CURRENCY_SYMBOL = "INR";

    // Allowance and deduction percentages
    public static final double HRA_RATE = 0.20; // 20% of Basic Pay
    public static final double DA_RATE = 0.10;  // 10% of Basic Pay
    public static final double PF_RATE = 0.12;  // 12% of Basic Pay (Full-Time & Manager only)

    // Simplified Professional Tax (flat monthly deduction when threshold is crossed)
    public static final double PROFESSIONAL_TAX_THRESHOLD = 15000.00;
    public static final double PROFESSIONAL_TAX_AMOUNT = 200.00;

    // Simplified Annual Income Tax Slabs (progressive, deducted monthly = annualTax / 12)
    public static final double TAX_SLAB_1_LIMIT = 300000.00;  // Up to 3,00,000 -> 0%
    public static final double TAX_SLAB_2_LIMIT = 600000.00;  // 3,00,001 to 6,00,000 -> 5%
    public static final double TAX_SLAB_3_LIMIT = 1000000.00; // 6,00,001 to 10,00,000 -> 10%

    public static final double TAX_RATE_SLAB_2 = 0.05;
    public static final double TAX_RATE_SLAB_3 = 0.10;
    public static final double TAX_RATE_SLAB_4 = 0.15;        // Above 10,00,000 -> 15%

    // Input boundary constants
    public static final double MAX_MONTHLY_HOURS = 744.0; // 31 days * 24 hours
    public static final int MONTHS_IN_YEAR = 12;

    private PayrollConfig() {
        // Utility class; prevent instantiation
    }

    /**
     * Rounds a monetary amount to two decimal places using standard half-up rounding.
     *
     * @param amount raw monetary value
     * @return value rounded to two decimal places
     */
    public static double round(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }

    /**
     * Computes monthly professional tax based on gross monthly salary.
     *
     * @param monthlyGross gross monthly salary
     * @return flat professional tax if gross exceeds threshold, otherwise 0.0
     */
    public static double calculateProfessionalTax(double monthlyGross) {
        if (monthlyGross > PROFESSIONAL_TAX_THRESHOLD) {
            return round(PROFESSIONAL_TAX_AMOUNT);
        }
        return 0.0;
    }

    /**
     * Computes monthly income tax using simplified progressive annual income slabs.
     *
     * @param monthlyGross gross monthly salary
     * @return monthly income tax deduction rounded to two decimal places
     */
    public static double calculateMonthlyIncomeTax(double monthlyGross) {
        double annualGross = monthlyGross * MONTHS_IN_YEAR;
        double annualTax;

        if (annualGross <= TAX_SLAB_1_LIMIT) {
            annualTax = 0.0;
        } else if (annualGross <= TAX_SLAB_2_LIMIT) {
            annualTax = (annualGross - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
        } else if (annualGross <= TAX_SLAB_3_LIMIT) {
            double slab2Tax = (TAX_SLAB_2_LIMIT - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
            annualTax = slab2Tax + (annualGross - TAX_SLAB_2_LIMIT) * TAX_RATE_SLAB_3;
        } else {
            double slab2Tax = (TAX_SLAB_2_LIMIT - TAX_SLAB_1_LIMIT) * TAX_RATE_SLAB_2;
            double slab3Tax = (TAX_SLAB_3_LIMIT - TAX_SLAB_2_LIMIT) * TAX_RATE_SLAB_3;
            annualTax = slab2Tax + slab3Tax + (annualGross - TAX_SLAB_3_LIMIT) * TAX_RATE_SLAB_4;
        }

        return round(annualTax / MONTHS_IN_YEAR);
    }
}
