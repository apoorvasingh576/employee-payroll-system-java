package payroll.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import payroll.enums.Department;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.model.Employee;

/**
 * Generic, type-safe in-memory repository for managing {@link Employee} entities.
 * Backed by a {@link HashMap} keyed by {@link Integer} employee IDs.
 *
 * @param <T> any subtype of {@link Employee}
 */
public class Repository<T extends Employee> {

    private final Map<Integer, T> storage = new HashMap<>();

    /**
     * Adds a new employee to the repository.
     * Demonstrates explicit wrapper usage via {@link Integer#valueOf(int)}.
     *
     * @param employee employee instance to store
     * @throws InvalidEmployeeDataException if the employee reference is null
     * @throws DuplicateEmployeeException   if an employee with the same ID already exists
     */
    public void add(T employee) throws InvalidEmployeeDataException, DuplicateEmployeeException {
        if (employee == null) {
            throw new InvalidEmployeeDataException("Employee record cannot be null.");
        }
        Integer idKey = Integer.valueOf(employee.getEmployeeId());
        if (storage.containsKey(idKey)) {
            throw new DuplicateEmployeeException(
                    "Employee with ID " + idKey + " already exists in the repository.");
        }
        storage.put(idKey, employee);
    }

    /**
     * Finds and returns an employee by ID.
     *
     * @param employeeId employee ID (autoboxed to Integer for map lookup)
     * @return matching employee
     * @throws EmployeeNotFoundException if no employee exists with the given ID
     */
    public T find(int employeeId) throws EmployeeNotFoundException {
        T employee = storage.get(employeeId); // Autoboxing int -> Integer
        if (employee == null) {
            throw new EmployeeNotFoundException(
                    "No employee found with ID " + employeeId + ".");
        }
        return employee;
    }

    /**
     * Updates an existing employee record in the repository.
     *
     * @param employee updated employee object carrying an existing ID
     * @throws InvalidEmployeeDataException if the employee reference is null
     * @throws EmployeeNotFoundException    if the ID does not exist in the repository
     */
    public void update(T employee) throws InvalidEmployeeDataException, EmployeeNotFoundException {
        if (employee == null) {
            throw new InvalidEmployeeDataException("Updated employee record cannot be null.");
        }
        Integer idKey = Integer.valueOf(employee.getEmployeeId());
        if (!storage.containsKey(idKey)) {
            throw new EmployeeNotFoundException(
                    "Cannot update: no employee found with ID " + idKey + ".");
        }
        storage.put(idKey, employee);
    }

    /**
     * Removes an employee by ID and returns the removed object.
     *
     * @param employeeId employee ID to remove
     * @return removed employee instance
     * @throws EmployeeNotFoundException if no employee exists with the given ID
     */
    public T remove(int employeeId) throws EmployeeNotFoundException {
        Integer idKey = Integer.valueOf(employeeId);
        T removed = storage.remove(idKey);
        if (removed == null) {
            throw new EmployeeNotFoundException(
                    "Cannot delete: no employee found with ID " + employeeId + ".");
        }
        return removed;
    }

    /**
     * Returns all stored employees ordered by employee ID.
     *
     * @return list of all employees
     */
    public List<T> getAll() {
        List<T> list = new ArrayList<>(storage.values());
        list.sort(Comparator.comparingInt(Employee::getEmployeeId));
        return list;
    }

    /**
     * Returns all employees belonging to a given department, sorted by ID.
     *
     * @param department department filter
     * @return list of matching employees
     */
    public List<T> findByDepartment(Department department) {
        List<T> result = new ArrayList<>();
        for (T employee : getAll()) {
            if (employee.getDepartment() == department) {
                result.add(employee);
            }
        }
        return result;
    }

    /**
     * Checks whether an employee ID exists in the repository.
     */
    public boolean exists(int employeeId) {
        return storage.containsKey(Integer.valueOf(employeeId));
    }

    /**
     * Returns total number of stored employee records.
     */
    public int size() {
        return storage.size();
    }

    /**
     * Clears all stored employee records.
     */
    public void clear() {
        storage.clear();
    }
}
