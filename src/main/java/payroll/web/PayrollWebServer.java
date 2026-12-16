package payroll.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import payroll.enums.Department;
import payroll.enums.Designation;
import payroll.enums.EmployeeType;
import payroll.exceptions.DuplicateEmployeeException;
import payroll.exceptions.EmployeeNotFoundException;
import payroll.exceptions.InvalidEmployeeDataException;
import payroll.model.Employee;
import payroll.model.FullTimeEmployee;
import payroll.model.Intern;
import payroll.model.Manager;
import payroll.model.PartTimeEmployee;
import payroll.service.PayrollService;
import payroll.service.PayrollService.DepartmentPayrollSummary;
import payroll.service.PayrollService.DepartmentResult;
import payroll.service.SalaryBreakdown;
import payroll.util.PayrollConfig;
import payroll.util.Validator;

/**
 * Lightweight embedded HTTP server using JDK 17's {@link HttpServer}
 * to expose {@link PayrollService} over a JSON API and serve the static web UI.
 */
public class PayrollWebServer {

    private static final int DEFAULT_PORT = 8080;
    private static final Path DEFAULT_PAYSLIP_DIR = Paths.get("payslips");

    private final PayrollService payrollService;
    private final Path webRoot;
    private final int port;
    private HttpServer server;

    public PayrollWebServer() {
        this(new PayrollService(), resolveWebRoot(), DEFAULT_PORT);
    }

    public PayrollWebServer(PayrollService payrollService, Path webRoot, int port) {
        this.payrollService = payrollService;
        this.webRoot = webRoot;
        this.port = port;
    }

    private static Path resolveWebRoot() {
        Path local = Paths.get("web");
        if (Files.isDirectory(local)) {
            return local;
        }
        return Paths.get("src", "main", "resources", "web");
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/meta", new ApiHandler(this::handleMeta));
        server.createContext("/api/employees", new ApiHandler(this::handleEmployees));
        server.createContext("/api/payslips", new ApiHandler(this::handlePayslips));
        server.createContext("/api/payroll/department", new ApiHandler(this::handleDepartmentPayroll));
        server.createContext("/", new StaticFileHandler(webRoot));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("============================================================");
        System.out.println("          " + PayrollConfig.COMPANY_NAME);
        System.out.println("      " + PayrollConfig.SYSTEM_SUBTITLE);
        System.out.println("============================================================");
        System.out.println("Web UI running at: http://localhost:" + port);
        System.out.println("Press Ctrl+C to stop the server.");
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    public int getPort() {
        return port;
    }

    // ---- API Handlers ----

    private void handleMeta(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendError(exchange, 405, "Method not allowed.");
            return;
        }

        List<Map<String, Object>> departments = new ArrayList<>();
        for (Department d : Department.values()) {
            departments.add(Map.of("code", d.name(), "displayName", d.getDisplayName()));
        }

        List<Map<String, Object>> designations = new ArrayList<>();
        for (Designation d : Designation.values()) {
            designations.add(Map.of("code", d.name(), "title", d.getTitle()));
        }

        List<Map<String, Object>> categories = new ArrayList<>();
        for (EmployeeType t : EmployeeType.values()) {
            categories.add(Map.of("code", t.name(), "label", t.getLabel()));
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("companyName", PayrollConfig.COMPANY_NAME);
        payload.put("systemSubtitle", PayrollConfig.SYSTEM_SUBTITLE);
        payload.put("currencySymbol", PayrollConfig.CURRENCY_SYMBOL);
        payload.put("maxMonthlyHours", PayrollConfig.MAX_MONTHLY_HOURS);
        payload.put("hraRate", PayrollConfig.HRA_RATE);
        payload.put("daRate", PayrollConfig.DA_RATE);
        payload.put("pfRate", PayrollConfig.PF_RATE);
        payload.put("departments", departments);
        payload.put("designations", designations);
        payload.put("employeeTypes", categories);

        sendJson(exchange, 200, payload);
    }

    private void handleEmployees(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();

        if ("/api/employees/demo".equals(path)) {
            if (!"POST".equals(method)) {
                sendError(exchange, 405, "Method not allowed.");
                return;
            }
            int added;
            int total;
            synchronized (payrollService) {
                added = payrollService.loadSampleEmployees();
                total = payrollService.getEmployeeCount();
            }
            sendJson(exchange, 200, Map.of("added", added, "totalCount", total));
            return;
        }

        if ("/api/employees".equals(path) || "/api/employees/".equals(path)) {
            switch (method) {
                case "GET" -> listEmployees(exchange);
                case "POST" -> createEmployee(exchange);
                default -> sendError(exchange, 405, "Method not allowed.");
            }
            return;
        }

        String prefix = "/api/employees/";
        if (path.startsWith(prefix)) {
            String rawId = path.substring(prefix.length());
            int id;
            try {
                id = Validator.parseEmployeeId(rawId);
            } catch (InvalidEmployeeDataException ex) {
                sendError(exchange, 400, ex.getMessage());
                return;
            }

            switch (method) {
                case "GET" -> getEmployee(exchange, id);
                case "PUT" -> updateEmployee(exchange, id);
                case "DELETE" -> deleteEmployee(exchange, id);
                default -> sendError(exchange, 405, "Method not allowed.");
            }
            return;
        }

        sendError(exchange, 404, "Endpoint not found.");
    }

    private void listEmployees(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
        String deptParam = query.get("department");
        String searchParam = query.get("q");

        List<Employee> employees;
        double totalNetAll;
        synchronized (payrollService) {
            if (deptParam != null && !deptParam.isBlank() && !"ALL".equalsIgnoreCase(deptParam)) {
                try {
                    Department dept = Validator.validateDepartment(deptParam);
                    employees = payrollService.getEmployeesByDepartment(dept);
                } catch (InvalidEmployeeDataException ex) {
                    sendError(exchange, 400, ex.getMessage());
                    return;
                }
            } else {
                employees = payrollService.getAllEmployees();
            }
            totalNetAll = payrollService.calculateTotalNetPayroll();
        }

        List<Map<String, Object>> serialized = new ArrayList<>();
        double filteredGross = 0.0;
        double filteredNet = 0.0;
        String term = searchParam == null ? "" : searchParam.trim().toLowerCase();

        for (Employee emp : employees) {
            if (!term.isEmpty()) {
                boolean matchesId = String.valueOf(emp.getEmployeeId()).contains(term);
                boolean matchesName = emp.getName().toLowerCase().contains(term);
                boolean matchesDesig = emp.getDesignation().getTitle().toLowerCase().contains(term);
                if (!matchesId && !matchesName && !matchesDesig) {
                    continue;
                }
            }
            serialized.add(toEmployeeMap(emp));
            filteredGross = PayrollConfig.round(filteredGross + emp.calculateGrossSalary());
            filteredNet = PayrollConfig.round(filteredNet + emp.calculateNetSalary());
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("employees", serialized);
        response.put("count", serialized.size());
        response.put("totalCount", payrollService.getEmployeeCount());
        response.put("filteredGrossPayroll", filteredGross);
        response.put("filteredNetPayroll", filteredNet);
        response.put("totalNetPayroll", totalNetAll);
        sendJson(exchange, 200, response);
    }

    private void getEmployee(HttpExchange exchange, int id) throws IOException {
        try {
            Employee emp;
            synchronized (payrollService) {
                emp = payrollService.searchEmployeeById(id);
            }
            sendJson(exchange, 200, toEmployeeMap(emp));
        } catch (EmployeeNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        }
    }

    private void createEmployee(HttpExchange exchange) throws IOException {
        try {
            Map<String, String> body = SimpleJson.parseObject(readRequestBody(exchange));
            int id = Validator.parseEmployeeId(body.get("employeeId"));
            String name = Validator.validateName(body.get("name"));
            Department dept = Validator.validateDepartment(body.get("department"));
            Designation desig = Validator.validateDesignation(body.get("designation"));
            LocalDate joiningDate = Validator.validateJoiningDate(body.get("joiningDate"));
            EmployeeType type = Validator.validateEmployeeType(body.get("employeeType"));

            Employee employee = buildEmployee(id, name, dept, desig, joiningDate, type, body);
            synchronized (payrollService) {
                payrollService.addEmployee(employee);
            }
            sendJson(exchange, 201, toEmployeeMap(employee));
        } catch (InvalidEmployeeDataException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (DuplicateEmployeeException ex) {
            sendError(exchange, 409, ex.getMessage());
        }
    }

    private void updateEmployee(HttpExchange exchange, int id) throws IOException {
        try {
            Map<String, String> body = SimpleJson.parseObject(readRequestBody(exchange));
            Employee updated;
            synchronized (payrollService) {
                Employee existing = payrollService.searchEmployeeById(id);

                if (hasText(body.get("name"))) {
                    existing.setName(Validator.validateName(body.get("name")));
                }
                if (hasText(body.get("department"))) {
                    existing.setDepartment(Validator.validateDepartment(body.get("department")));
                }
                if (hasText(body.get("designation"))) {
                    existing.setDesignation(Validator.validateDesignation(body.get("designation")));
                }
                if (hasText(body.get("joiningDate"))) {
                    existing.setJoiningDate(Validator.validateJoiningDate(body.get("joiningDate")));
                }

                if (existing instanceof Manager manager) {
                    if (hasText(body.get("basicSalary"))) {
                        manager.setBasicSalary(Validator.validateSalaryOrStipend(
                                parseDouble(body.get("basicSalary"), "Basic salary"), "Basic salary"));
                    }
                    if (hasText(body.get("managementAllowance"))) {
                        manager.setManagementAllowance(Validator.validateNonNegativeAmount(
                                parseDouble(body.get("managementAllowance"), "Management allowance"),
                                "Management allowance"));
                    }
                    if (hasText(body.get("performanceBonus"))) {
                        manager.setPerformanceBonus(Validator.validateNonNegativeAmount(
                                parseDouble(body.get("performanceBonus"), "Performance bonus"),
                                "Performance bonus"));
                    }
                } else if (existing instanceof FullTimeEmployee fullTime) {
                    if (hasText(body.get("basicSalary"))) {
                        fullTime.setBasicSalary(Validator.validateSalaryOrStipend(
                                parseDouble(body.get("basicSalary"), "Basic salary"), "Basic salary"));
                    }
                } else if (existing instanceof PartTimeEmployee partTime) {
                    if (hasText(body.get("hourlyRate"))) {
                        partTime.setHourlyRate(Validator.validateHourlyRate(
                                parseDouble(body.get("hourlyRate"), "Hourly rate")));
                    }
                    if (hasText(body.get("hoursWorked"))) {
                        partTime.setHoursWorked(Validator.validateHoursWorked(
                                parseDouble(body.get("hoursWorked"), "Hours worked")));
                    }
                } else if (existing instanceof Intern intern) {
                    if (hasText(body.get("monthlyStipend"))) {
                        intern.setMonthlyStipend(Validator.validateSalaryOrStipend(
                                parseDouble(body.get("monthlyStipend"), "Monthly stipend"),
                                "Monthly stipend"));
                    }
                }

                payrollService.updateEmployee(existing);
                updated = existing;
            }
            sendJson(exchange, 200, toEmployeeMap(updated));
        } catch (EmployeeNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        } catch (InvalidEmployeeDataException ex) {
            sendError(exchange, 400, ex.getMessage());
        }
    }

    private void deleteEmployee(HttpExchange exchange, int id) throws IOException {
        try {
            Employee removed;
            synchronized (payrollService) {
                removed = payrollService.deleteEmployee(id);
            }
            sendJson(
                    exchange,
                    200,
                    Map.of("deletedId", removed.getEmployeeId(), "name", removed.getName()));
        } catch (EmployeeNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        }
    }

    private void handlePayslips(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        String path = exchange.getRequestURI().getPath();
        String prefix = "/api/payslips/";
        if (!path.startsWith(prefix)) {
            sendError(exchange, 404, "Endpoint not found.");
            return;
        }

        String rest = path.substring(prefix.length());
        boolean isSave = rest.endsWith("/save");
        String rawId = isSave ? rest.substring(0, rest.length() - "/save".length()) : rest;

        int id;
        try {
            id = Validator.parseEmployeeId(rawId);
        } catch (InvalidEmployeeDataException ex) {
            sendError(exchange, 400, ex.getMessage());
            return;
        }

        if (isSave) {
            if (!"POST".equals(method)) {
                sendError(exchange, 405, "Method not allowed.");
                return;
            }
            try {
                Path saved;
                synchronized (payrollService) {
                    saved = payrollService.saveIndividualPayslip(id, DEFAULT_PAYSLIP_DIR);
                }
                sendJson(
                        exchange,
                        200,
                        Map.of(
                                "savedPath", saved.toAbsolutePath().toString(),
                                "fileName", saved.getFileName().toString()));
            } catch (EmployeeNotFoundException ex) {
                sendError(exchange, 404, ex.getMessage());
            }
            return;
        }

        if (!"GET".equals(method)) {
            sendError(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            Employee emp;
            String formattedText;
            synchronized (payrollService) {
                emp = payrollService.searchEmployeeById(id);
                formattedText = payrollService.generateIndividualPayslip(id);
            }
            Map<String, Object> response = new LinkedHashMap<>();
            response.put("employee", toEmployeeMap(emp));
            response.put("generatedOn", LocalDate.now().toString());
            response.put("formattedText", formattedText);
            sendJson(exchange, 200, response);
        } catch (EmployeeNotFoundException ex) {
            sendError(exchange, 404, ex.getMessage());
        }
    }

    private void handleDepartmentPayroll(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendError(exchange, 405, "Method not allowed.");
            return;
        }

        try {
            Map<String, String> body = SimpleJson.parseObject(readRequestBody(exchange));
            String deptRaw = body.get("department");
            Department targetDept = null;
            if (hasText(deptRaw) && !"ALL".equalsIgnoreCase(deptRaw.trim())) {
                targetDept = Validator.validateDepartment(deptRaw);
            }
            boolean saveToFiles = "true".equalsIgnoreCase(body.get("saveToFiles"));

            DepartmentPayrollSummary summary;
            synchronized (payrollService) {
                summary = payrollService.processDepartmentPayroll(
                        targetDept, saveToFiles, DEFAULT_PAYSLIP_DIR);
            }

            List<Map<String, Object>> results = new ArrayList<>();
            for (DepartmentResult r : summary.departmentResults()) {
                List<String> fileNames = new ArrayList<>();
                for (Path p : r.savedFiles()) {
                    fileNames.add(p.getFileName().toString());
                }
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("department", r.department().name());
                item.put("displayName", r.department().getDisplayName());
                item.put("threadName", r.threadName());
                item.put("employeeCount", r.employeeCount());
                item.put("totalGross", r.totalGross());
                item.put("totalNet", r.totalNet());
                item.put("payslips", r.payslips());
                item.put("savedFiles", fileNames);
                item.put("fileSaveError", r.fileSaveError() == null ? null : r.fileSaveError().getMessage());
                results.add(item);
            }

            Map<String, Object> response = new LinkedHashMap<>();
            response.put("totalEmployeesProcessed", summary.totalEmployeesProcessed());
            response.put("overallGrossExpenditure", summary.overallGrossExpenditure());
            response.put("overallNetExpenditure", summary.overallNetExpenditure());
            response.put("departmentResults", results);
            sendJson(exchange, 200, response);
        } catch (InvalidEmployeeDataException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            sendError(exchange, 500, "Department payroll processing interrupted.");
        }
    }

    // ---- Helpers ----

    private Employee buildEmployee(
            int id,
            String name,
            Department dept,
            Designation desig,
            LocalDate joiningDate,
            EmployeeType type,
            Map<String, String> body)
            throws InvalidEmployeeDataException {
        return switch (type) {
            case FULL_TIME -> {
                double basic = Validator.validateSalaryOrStipend(
                        parseDouble(body.get("basicSalary"), "Basic salary"), "Basic salary");
                yield new FullTimeEmployee(id, name, dept, desig, joiningDate, basic);
            }
            case PART_TIME -> {
                double rate = Validator.validateHourlyRate(
                        parseDouble(body.get("hourlyRate"), "Hourly rate"));
                double hours = Validator.validateHoursWorked(
                        parseDouble(body.get("hoursWorked"), "Hours worked"));
                yield new PartTimeEmployee(id, name, dept, desig, joiningDate, rate, hours);
            }
            case MANAGER -> {
                double basic = Validator.validateSalaryOrStipend(
                        parseDouble(body.get("basicSalary"), "Basic salary"), "Basic salary");
                double allowance = Validator.validateNonNegativeAmount(
                        parseDoubleOrZero(body.get("managementAllowance"), "Management allowance"),
                        "Management allowance");
                double bonus = Validator.validateNonNegativeAmount(
                        parseDoubleOrZero(body.get("performanceBonus"), "Performance bonus"),
                        "Performance bonus");
                yield new Manager(id, name, dept, desig, joiningDate, basic, allowance, bonus);
            }
            case INTERN -> {
                double stipend = Validator.validateSalaryOrStipend(
                        parseDouble(body.get("monthlyStipend"), "Monthly stipend"),
                        "Monthly stipend");
                yield new Intern(id, name, dept, desig, joiningDate, stipend);
            }
        };
    }

    private Map<String, Object> toEmployeeMap(Employee emp) {
        SalaryBreakdown s = SalaryBreakdown.fromEmployee(emp);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("employeeId", emp.getEmployeeId());
        map.put("name", emp.getName());
        map.put("department", emp.getDepartment().name());
        map.put("departmentName", emp.getDepartment().getDisplayName());
        map.put("designation", emp.getDesignation().name());
        map.put("designationTitle", emp.getDesignation().getTitle());
        map.put("employeeType", emp.getEmployeeType().name());
        map.put("employeeTypeLabel", emp.getEmployeeType().getLabel());
        map.put("joiningDate", emp.getJoiningDate().toString());

        if (emp instanceof Manager manager) {
            map.put("basicSalary", manager.getBasicSalary());
            map.put("managementAllowance", manager.getManagementAllowance());
            map.put("performanceBonus", manager.getPerformanceBonus());
        } else if (emp instanceof FullTimeEmployee fullTime) {
            map.put("basicSalary", fullTime.getBasicSalary());
        } else if (emp instanceof PartTimeEmployee partTime) {
            map.put("hourlyRate", partTime.getHourlyRate());
            map.put("hoursWorked", partTime.getHoursWorked());
        } else if (emp instanceof Intern intern) {
            map.put("monthlyStipend", intern.getMonthlyStipend());
        }

        map.put("basicPay", s.getBasicPay());
        map.put("hra", s.getHra());
        map.put("da", s.getDa());
        map.put("grossSalary", s.getGrossSalary());
        map.put("pfDeduction", s.getPfDeduction());
        map.put("professionalTax", s.getProfessionalTax());
        map.put("incomeTax", s.getIncomeTax());
        map.put("totalDeductions", s.getTotalDeductions());
        map.put("netSalary", s.getNetSalary());
        return map;
    }

    private static double parseDouble(String raw, String fieldName)
            throws InvalidEmployeeDataException {
        if (!hasText(raw)) {
            throw new InvalidEmployeeDataException(fieldName + " is required.");
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidEmployeeDataException(fieldName + " must be a valid number.", ex);
        }
    }

    private static double parseDoubleOrZero(String raw, String fieldName)
            throws InvalidEmployeeDataException {
        if (!hasText(raw)) {
            return 0.0;
        }
        return parseDouble(raw, fieldName);
    }

    private static boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String pair : rawQuery.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                String k = urlDecode(pair.substring(0, eq));
                String v = urlDecode(pair.substring(eq + 1));
                params.put(k, v);
            }
        }
        return params;
    }

    private static String urlDecode(String s) {
        return java.net.URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    private static void sendJson(HttpExchange exchange, int status, Object data)
            throws IOException {
        byte[] bytes = SimpleJson.stringify(data).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange exchange, int status, String message)
            throws IOException {
        sendJson(exchange, status, Map.of("error", message));
    }

    @FunctionalInterface
    private interface CheckedHandler {
        void handle(HttpExchange exchange) throws IOException;
    }

    private static class ApiHandler implements HttpHandler {
        private final CheckedHandler delegate;

        ApiHandler(CheckedHandler delegate) {
            this.delegate = delegate;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                delegate.handle(exchange);
            } catch (Exception ex) {
                sendError(exchange, 500, "Internal server error: " + ex.getMessage());
            }
        }
    }

    private static class StaticFileHandler implements HttpHandler {
        private final Path webRoot;

        StaticFileHandler(Path webRoot) {
            this.webRoot = webRoot.toAbsolutePath().normalize();
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendError(exchange, 405, "Method not allowed.");
                return;
            }
            String reqPath = exchange.getRequestURI().getPath();
            if ("/".equals(reqPath) || reqPath.isEmpty()) {
                reqPath = "/index.html";
            }
            Path target = webRoot.resolve(reqPath.substring(1)).normalize();
            if (!target.startsWith(webRoot) || !Files.isRegularFile(target)) {
                byte[] notFound = "404 Not Found".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, notFound.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(notFound);
                }
                return;
            }

            byte[] content = Files.readAllBytes(target);
            exchange.getResponseHeaders().set("Content-Type", contentType(target.getFileName().toString()));
            exchange.sendResponseHeaders(200, content.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(content);
            }
        }

        private static String contentType(String fileName) {
            if (fileName.endsWith(".html")) {
                return "text/html; charset=utf-8";
            }
            if (fileName.endsWith(".css")) {
                return "text/css; charset=utf-8";
            }
            if (fileName.endsWith(".js")) {
                return "application/javascript; charset=utf-8";
            }
            if (fileName.endsWith(".svg")) {
                return "image/svg+xml";
            }
            return "application/octet-stream";
        }
    }

    /**
     * Minimal dependency-free JSON serializer and flat-object parser for JDK 17.
     */
    static final class SimpleJson {

        private SimpleJson() {}

        static String stringify(Object value) {
            if (value == null) {
                return "null";
            }
            if (value instanceof Boolean || value instanceof Number) {
                return value.toString();
            }
            if (value instanceof String s) {
                return quote(s);
            }
            if (value instanceof Map<?, ?> map) {
                StringBuilder sb = new StringBuilder("{");
                boolean first = true;
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    if (!first) {
                        sb.append(',');
                    }
                    first = false;
                    sb.append(quote(String.valueOf(entry.getKey())))
                            .append(':')
                            .append(stringify(entry.getValue()));
                }
                sb.append('}');
                return sb.toString();
            }
            if (value instanceof List<?> list) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < list.size(); i++) {
                    if (i > 0) {
                        sb.append(',');
                    }
                    sb.append(stringify(list.get(i)));
                }
                sb.append(']');
                return sb.toString();
            }
            return quote(value.toString());
        }

        private static String quote(String s) {
            StringBuilder sb = new StringBuilder("\"");
            for (int i = 0; i < s.length(); i++) {
                char c = s.charAt(i);
                switch (c) {
                    case '"' -> sb.append("\\\"");
                    case '\\' -> sb.append("\\\\");
                    case '\b' -> sb.append("\\b");
                    case '\f' -> sb.append("\\f");
                    case '\n' -> sb.append("\\n");
                    case '\r' -> sb.append("\\r");
                    case '\t' -> sb.append("\\t");
                    default -> {
                        if (c < 0x20) {
                            sb.append(String.format("\\u%04x", (int) c));
                        } else {
                            sb.append(c);
                        }
                    }
                }
            }
            sb.append('"');
            return sb.toString();
        }

        static Map<String, String> parseObject(String json) throws InvalidEmployeeDataException {
            Map<String, String> result = new LinkedHashMap<>();
            if (json == null || json.trim().isEmpty()) {
                return result;
            }
            Parser parser = new Parser(json.trim());
            parser.parseObjectInto(result);
            return result;
        }

        private static final class Parser {
            private final String s;
            private int pos = 0;

            Parser(String s) {
                this.s = s;
            }

            void parseObjectInto(Map<String, String> out) throws InvalidEmployeeDataException {
                skipWhitespace();
                expect('{');
                skipWhitespace();
                if (peek() == '}') {
                    pos++;
                    return;
                }
                while (true) {
                    skipWhitespace();
                    String key = parseString();
                    skipWhitespace();
                    expect(':');
                    skipWhitespace();
                    String val = parsePrimitiveAsString();
                    out.put(key, val);
                    skipWhitespace();
                    char next = peek();
                    if (next == ',') {
                        pos++;
                    } else if (next == '}') {
                        pos++;
                        return;
                    } else {
                        throw new InvalidEmployeeDataException("Malformed JSON request payload.");
                    }
                }
            }

            private String parseString() throws InvalidEmployeeDataException {
                expect('"');
                StringBuilder sb = new StringBuilder();
                while (pos < s.length()) {
                    char c = s.charAt(pos++);
                    if (c == '"') {
                        return sb.toString();
                    }
                    if (c == '\\') {
                        if (pos >= s.length()) {
                            throw new InvalidEmployeeDataException("Malformed JSON string escape.");
                        }
                        char esc = s.charAt(pos++);
                        switch (esc) {
                            case '"', '\\', '/' -> sb.append(esc);
                            case 'b' -> sb.append('\b');
                            case 'f' -> sb.append('\f');
                            case 'n' -> sb.append('\n');
                            case 'r' -> sb.append('\r');
                            case 't' -> sb.append('\t');
                            case 'u' -> {
                                if (pos + 4 > s.length()) {
                                    throw new InvalidEmployeeDataException("Invalid unicode escape.");
                                }
                                sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
                                pos += 4;
                            }
                            default -> throw new InvalidEmployeeDataException("Invalid JSON escape.");
                        }
                    } else {
                        sb.append(c);
                    }
                }
                throw new InvalidEmployeeDataException("Unterminated JSON string.");
            }

            private String parsePrimitiveAsString() throws InvalidEmployeeDataException {
                if (pos >= s.length()) {
                    throw new InvalidEmployeeDataException("Unexpected end of JSON.");
                }
                char c = s.charAt(pos);
                if (c == '"') {
                    return parseString();
                }
                int start = pos;
                while (pos < s.length()) {
                    char ch = s.charAt(pos);
                    if (ch == ',' || ch == '}' || Character.isWhitespace(ch)) {
                        break;
                    }
                    pos++;
                }
                String token = s.substring(start, pos);
                return "null".equals(token) ? null : token;
            }

            private void expect(char expected) throws InvalidEmployeeDataException {
                if (pos >= s.length() || s.charAt(pos) != expected) {
                    throw new InvalidEmployeeDataException("Malformed JSON request payload.");
                }
                pos++;
            }

            private char peek() throws InvalidEmployeeDataException {
                if (pos >= s.length()) {
                    throw new InvalidEmployeeDataException("Unexpected end of JSON.");
                }
                return s.charAt(pos);
            }

            private void skipWhitespace() {
                while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
                    pos++;
                }
            }
        }
    }
}
