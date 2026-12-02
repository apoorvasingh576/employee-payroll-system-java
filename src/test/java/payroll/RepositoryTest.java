package payroll;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.model.Employee;
import payroll.model.FullTimeEmployee;
import payroll.model.Intern;
import payroll.repository.Repository;

class RepositoryTest {

    private Repository<Employee> repository;

    @BeforeEach
    void setUp() {
        repository = new Repository<>();
    }

    @Test
    void addAndFindEmployeeSucceeds() throws Exception {
        Employee emp = new FullTimeEmployee(
                101, "Aarav Sharma", Department.CSE, Designation.SOFTWARE_ENGINEER,
                LocalDate.of(2024, 6, 15), 40000.0);

        repository.add(emp);

        Employee found = repository.find(101);
        assertEquals("Aarav Sharma", found.getName());
        assertTrue(repository.exists(101));
        assertEquals(1, repository.size());
    }

    @Test
    void addingDuplicateIdThrowsDuplicateEmployeeException() throws Exception {
        Employee first = new FullTimeEmployee(
                101, "Aarav Sharma", Department.CSE, Designation.SOFTWARE_ENGINEER,
                LocalDate.of(2024, 6, 15), 40000.0);
        Employee duplicate = new Intern(
                101, "Other Person", Department.ECE, Designation.INTERN_TRAINEE,
                LocalDate.of(2025, 1, 1), 12000.0);

        repository.add(first);
        assertThrows(DuplicateEmployeeException.class, () -> repository.add(duplicate));
    }

    @Test
    void findingMissingIdThrowsEmployeeNotFoundException() {
        assertThrows(EmployeeNotFoundException.class, () -> repository.find(999));
    }

    @Test
    void addNullThrowsInvalidEmployeeDataException() {
        assertThrows(InvalidEmployeeDataException.class, () -> repository.add(null));
    }

    @Test
    void updateAndDeleteWorkCorrectly() throws Exception {
        FullTimeEmployee emp = new FullTimeEmployee(
                201, "Vikram Rao", Department.MECH, Designation.SENIOR_ENGINEER,
                LocalDate.of(2023, 5, 1), 50000.0);
        repository.add(emp);

        emp.setBasicSalary(55000.0);
        emp.setName("Vikram K Rao");
        repository.update(emp);

        FullTimeEmployee updated = (FullTimeEmployee) repository.find(201);
        assertEquals("Vikram K Rao", updated.getName());
        assertEquals(55000.0, updated.getBasicSalary(), 0.01);

        Employee removed = repository.remove(201);
        assertEquals(201, removed.getEmployeeId());
        assertFalse(repository.exists(201));
        assertThrows(EmployeeNotFoundException.class, () -> repository.remove(201));
    }

    @Test
    void getAllReturnsSortedListAndFiltersByDepartment() throws Exception {
        repository.add(new Intern(305, "C", Department.CSE, Designation.INTERN_TRAINEE, LocalDate.of(2025, 1, 1), 10000));
        repository.add(new Intern(102, "A", Department.ECE, Designation.INTERN_TRAINEE, LocalDate.of(2025, 1, 1), 10000));
        repository.add(new Intern(204, "B", Department.CSE, Designation.INTERN_TRAINEE, LocalDate.of(2025, 1, 1), 10000));

        List<Employee> all = repository.getAll();
        assertEquals(List.of(102, 204, 305), all.stream().map(Employee::getEmployeeId).toList());

        List<Employee> cse = repository.findByDepartment(Department.CSE);
        assertEquals(List.of(204, 305), cse.stream().map(Employee::getEmployeeId).toList());
    }
}
