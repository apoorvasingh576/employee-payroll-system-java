package payroll.service;

/**
 * Contract for any entity whose monthly net payable salary can be calculated.
 */
public interface Payable {

    /**
     * Calculates the monthly net salary after applying allowances and deductions.
     *
     * @return net payable salary rounded to two decimal places
     */
    double calculateNetSalary();
}
