package com.payroll.repository;

import com.payroll.enums.Department;
import com.payroll.exceptions.DuplicateEmployeeException;
import com.payroll.exceptions.EmployeeNotFoundException;
import com.payroll.exceptions.InvalidEmployeeDataException;
import com.payroll.model.Employee;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class Repository<T extends Employee> {

    private final ConcurrentHashMap<Integer, T> storage = new ConcurrentHashMap<>();

    public void add(T employee) throws DuplicateEmployeeException, InvalidEmployeeDataException {
        if (employee == null) {
            throw new InvalidEmployeeDataException("Employee record cannot be null.");
        }
        Integer id = Integer.valueOf(employee.getEmployeeId());
        T existing = storage.putIfAbsent(id, employee);
        if (existing != null) {
            throw new DuplicateEmployeeException(
                    "Employee with ID " + employee.getEmployeeId() + " already exists in the repository."
            );
        }
    }

    public T find(int employeeId) throws EmployeeNotFoundException {
        T employee = storage.get(Integer.valueOf(employeeId));
        if (employee == null) {
            throw new EmployeeNotFoundException("No employee found with ID " + employeeId + ".");
        }
        return employee;
    }

    public void update(T employee) throws EmployeeNotFoundException, InvalidEmployeeDataException {
        if (employee == null) {
            throw new InvalidEmployeeDataException("Updated employee record cannot be null.");
        }
        Integer id = Integer.valueOf(employee.getEmployeeId());
        T previous = storage.replace(id, employee);
        if (previous == null) {
            throw new EmployeeNotFoundException(
                    "Cannot update: no employee found with ID " + employee.getEmployeeId() + "."
            );
        }
    }

    public T remove(int employeeId) throws EmployeeNotFoundException {
        T removed = storage.remove(Integer.valueOf(employeeId));
        if (removed == null) {
            throw new EmployeeNotFoundException(
                    "Cannot delete: no employee found with ID " + employeeId + "."
            );
        }
        return removed;
    }

    public List<T> getAll() {
        return storage.values().stream()
                .sorted(Comparator.comparingInt(Employee::getEmployeeId))
                .toList();
    }

    public List<T> findByDepartment(Department department) {
        return storage.values().stream()
                .filter(emp -> emp.getDepartment() == department)
                .sorted(Comparator.comparingInt(Employee::getEmployeeId))
                .toList();
    }

    public boolean exists(int employeeId) {
        return storage.containsKey(Integer.valueOf(employeeId));
    }

    public int size() {
        return storage.size();
    }

    public void clear() {
        storage.clear();
    }
}
