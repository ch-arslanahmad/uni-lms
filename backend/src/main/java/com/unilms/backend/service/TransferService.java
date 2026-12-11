package com.unilms.backend.service;

import com.unilms.backend.model.Enrollment;
import com.unilms.backend.model.Subject;
import com.unilms.backend.model.UserAccount;
import com.unilms.backend.model.UserAccount.Role;
import com.unilms.backend.model.generated.ImportCredential;
import com.unilms.backend.model.generated.ImportResult;
import com.unilms.backend.model.generated.ImportRowError;
import com.unilms.backend.repository.EnrollmentMapper;
import com.unilms.backend.repository.SubjectMapper;
import com.unilms.backend.repository.TransferMapper;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.csv.CSVParser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Bulk CSV transfer for users, enrolments and subjects.
 *
 * An import validates every row before it writes: any row error means the
 * whole file is rejected and nothing is inserted. Inserting row by row
 * would leave the database half-imported if the server died mid-file, and
 * a retry could then double-insert the rows that already landed — with one
 * transaction the file either lands completely or not at all, so a retry
 * sees exactly the state it saw before. Passwords are generated with
 * SecureRandom and stored only as BCrypt hashes; the plain text is returned
 * once in the response and never persisted.
 */
@Service
@RequiredArgsConstructor
public class TransferService {

    private static final String USERS = "users";
    private static final String ENROLLMENTS = "enrollments";
    private static final String SUBJECTS = "subjects";

    private static final List<String> USERS_HEADERS = List.of(
        "name",
        "email",
        "role",
        "department_code"
    );
    private static final List<String> ENROLLMENT_HEADERS = List.of(
        "student_roll_no",
        "term_name",
        "class_section_code"
    );
    private static final List<String> SUBJECT_HEADERS = List.of(
        "subject_code",
        "title",
        "department_code",
        "credit_hours"
    );

    /** Matches the contract limit; a file above it is rejected as a file error. */
    private static final int MAX_ROWS = 5000;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String PASSWORD_UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String PASSWORD_LOWER = "abcdefghijkmnpqrstuvwxyz";
    private static final String PASSWORD_DIGITS = "23456789";
    private static final String PASSWORD_SYMBOLS = "!@#$%&*?";
    private static final String PASSWORD_ALL =
        PASSWORD_UPPER + PASSWORD_LOWER + PASSWORD_DIGITS + PASSWORD_SYMBOLS;
    private static final int PASSWORD_LENGTH = 12;

    private final TransferMapper transferMapper;
    private final SubjectMapper subjectMapper;
    private final EnrollmentMapper enrollmentMapper;
    private final PasswordEncoder passwordEncoder;

    // ---------------------------------------------------------------- users

    @Transactional
    public ImportResult importUsers(byte[] fileBytes) {
        List<List<String>> rows;
        try {
            rows = parse(fileBytes, USERS_HEADERS);
        } catch (ImportRejectedException e) {
            return e.getResult();
        }
        List<ImportRowError> errors = new ArrayList<>();
        List<UserAccount> accounts = new ArrayList<>();
        List<ImportCredential> credentials = new ArrayList<>();
        Set<String> seenEmails = new HashSet<>();
        Set<String> seenUsernames = new HashSet<>();
        boolean adminAccountAlreadyExists = transferMapper.existsAdmin();
        boolean adminSeenInCsv = false;

        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int rowNumber = i + 1; // 1-based, header excluded
            if (row.size() != USERS_HEADERS.size()) {
                errors.add(rowError(rowNumber, "row", "Expected 4 columns, found " + row.size()));
                continue;
            }
            String name = cell(row, 0);
            String email = cell(row, 1);
            String roleValue = cell(row, 2).toLowerCase(Locale.ROOT);
            String departmentCode = cell(row, 3);

            if (name.isEmpty()) {
                errors.add(rowError(rowNumber, "name", "Name is required."));
            }
            if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
                errors.add(rowError(rowNumber, "email", "Not a valid email address: \"" + email + "\"."));
            }
            Role role;
            try {
                role = Role.fromValue(roleValue); // throws unless student/teacher/admin
            } catch (IllegalArgumentException e) {
                errors.add(rowError(rowNumber, "role", "Role must be student, teacher or admin, got \"" + roleValue + "\"."));
                role = null;
            }
            if (role == Role.ADMIN) {
                if (adminAccountAlreadyExists) {
                    errors.add(rowError(rowNumber, "role", "An admin account already exists; only one admin account is allowed."));
                } else if (adminSeenInCsv) {
                    errors.add(rowError(rowNumber, "role", "Only one admin account may be included in an import."));
                } else {
                    adminSeenInCsv = true;
                }
            }

            // Admin accounts have no department; the mock store writes the
            // pseudo-code ALL for them, so both spellings are accepted.
            Long departmentId = null;
            boolean blankOrAll = departmentCode.isEmpty() || "ALL".equalsIgnoreCase(departmentCode);
            if (blankOrAll) {
                if (role != null && role != Role.ADMIN) {
                    errors.add(rowError(rowNumber, "department_code", "Department is required for " + roleValue + " accounts."));
                }
            } else {
                departmentId = transferMapper.findDepartmentIdByCode(departmentCode);
                if (departmentId == null) {
                    errors.add(rowError(rowNumber, "department_code", "Unknown department \"" + departmentCode + "\"."));
                }
            }

            String username = deriveUsername(email);
            if (username.isEmpty()) {
                errors.add(rowError(rowNumber, "email", "No username can be derived from \"" + email + "\"."));
            } else if (seenUsernames.contains(username) || transferMapper.existsByUsername(username)) {
                errors.add(rowError(rowNumber, "email", "Username \"" + username + "\" is already taken."));
            }
            if (!email.isEmpty() && (seenEmails.contains(email.toLowerCase(Locale.ROOT)) || transferMapper.existsByEmail(email))) {
                errors.add(rowError(rowNumber, "email", "Email \"" + email + "\" is already registered."));
            }

            if (!hasErrorFor(errors, rowNumber)) {
                // all validations for this row passed
                seenEmails.add(email.toLowerCase(Locale.ROOT));
                seenUsernames.add(username);
                String password = generatePassword();
                UserAccount account = new UserAccount();
                account.setUsername(username);
                account.setEmail(email);
                account.setFullName(name);
                account.setGlobalRole(role);
                account.setPasswordHash(passwordEncoder.encode(password));
                account.setDisabled(false);
                account.setCreatedAt(OffsetDateTime.now());
                account.setDepartmentId(departmentId);
                accounts.add(account);
                credentials.add(
                    new ImportCredential(rowNumber, username, email, password)
                );
            }
        }

        if (!errors.isEmpty()) {
            return new ImportResult(0, List.of(), errors);
        }
        try {
            return insertUsers(accounts, credentials);
        } catch (DataIntegrityViolationException e) {
            throw conflict(e);
        }
    }

    // ---------------------------------------------------------- enrolments

    @Transactional
    public ImportResult importEnrollments(byte[] fileBytes) {
        List<List<String>> rows;
        try {
            rows = parse(fileBytes, ENROLLMENT_HEADERS);
        } catch (ImportRejectedException e) {
            return e.getResult();
        }
        List<ImportRowError> errors = new ArrayList<>();
        List<Enrollment> enrollments = new ArrayList<>();
        Set<String> seenRows = new HashSet<>();

        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int rowNumber = i + 1;
            if (row.size() != ENROLLMENT_HEADERS.size()) {
                errors.add(rowError(rowNumber, "row", "Expected 3 columns, found " + row.size()));
                continue;
            }
            String rollNo = cell(row, 0);
            String termName = cell(row, 1);
            String sectionCode = cell(row, 2);
            OffsetDateTime now = OffsetDateTime.now();
            Long studentId = null;
            Long sectionId = null;

            if (rollNo.isEmpty()) {
                errors.add(rowError(rowNumber, "student_roll_no", "Roll no is required."));
            } else {
                try {
                    studentId = transferMapper.findStudentIdByRollNo(Long.parseLong(rollNo));
                } catch (NumberFormatException e) {
                    errors.add(rowError(rowNumber, "student_roll_no", "Roll no must be the student's user id, got \"" + rollNo + "\"."));
                }
                if (studentId == null && rollNo.matches("\\d+")) {
                    errors.add(rowError(rowNumber, "student_roll_no", "No student with user id \"" + rollNo + "\"."));
                }
            }
            if (termName.isEmpty()) {
                errors.add(rowError(rowNumber, "term_name", "Term is required."));
            }
            if (sectionCode.isEmpty()) {
                errors.add(rowError(rowNumber, "class_section_code", "Class section is required."));
            } else if (!termName.isEmpty()) {
                List<com.unilms.backend.model.Section> matches = transferMapper.findSectionsByTermAndCode(termName, sectionCode);
                if (matches.isEmpty()) {
                    errors.add(rowError(rowNumber, "class_section_code", "No section \"" + sectionCode + "\" in \"" + termName + "\"."));
                } else if (matches.size() > 1) {
                    errors.add(rowError(rowNumber, "class_section_code", "Section \"" + sectionCode + "\" is used by " + matches.size() + " subjects in \"" + termName + "\"; the CSV cannot tell them apart."));
                } else {
                    sectionId = matches.get(0).getSectionId();
                }
            }

            boolean ok = !hasErrorFor(errors, rowNumber);
            if (ok && sectionId != null && studentId != null) {
                String key = studentId + "|" + sectionId;
                if (seenRows.contains(key) || enrollmentMapper.exists(sectionId, studentId)) {
                    ok = false;
                    errors.add(rowError(rowNumber, "class_section_code", "This student is already enrolled in that section."));
                }
            }
            if (ok && sectionId != null && studentId != null) {
                seenRows.add(studentId + "|" + sectionId);
                Enrollment enrollment = new Enrollment();
                enrollment.setSectionId(sectionId);
                enrollment.setStudentId(studentId);
                enrollment.setEnrolledAt(now);
                enrollments.add(enrollment);
            }
        }

        if (!errors.isEmpty()) {
            return new ImportResult(0, List.of(), errors);
        }
        try {
            return insertEnrollments(enrollments);
        } catch (DataIntegrityViolationException e) {
            throw conflict(e);
        }
    }

    // ------------------------------------------------------------- subjects

    @Transactional
    public ImportResult importSubjects(byte[] fileBytes) {
        List<List<String>> rows;
        try {
            rows = parse(fileBytes, SUBJECT_HEADERS);
        } catch (ImportRejectedException e) {
            return e.getResult();
        }
        List<ImportRowError> errors = new ArrayList<>();
        List<Subject> subjects = new ArrayList<>();
        Set<String> seenCodes = new HashSet<>();

        for (int i = 0; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int rowNumber = i + 1;
            if (row.size() != SUBJECT_HEADERS.size()) {
                errors.add(rowError(rowNumber, "row", "Expected 4 columns, found " + row.size()));
                continue;
            }
            String code = cell(row, 0);
            String title = cell(row, 1);
            String departmentCode = cell(row, 2);
            String creditValue = cell(row, 3);

            if (code.isEmpty()) {
                errors.add(rowError(rowNumber, "subject_code", "Subject code is required."));
            } else if (seenCodes.contains(code) || transferMapper.findSubjectIdByCode(code) != null) {
                errors.add(rowError(rowNumber, "subject_code", "Subject \"" + code + "\" already exists."));
            }
            if (title.isEmpty()) {
                errors.add(rowError(rowNumber, "title", "Title is required."));
            }
            Long departmentId = null;
            if (departmentCode.isEmpty()) {
                errors.add(rowError(rowNumber, "department_code", "Department is required."));
            } else {
                departmentId = transferMapper.findDepartmentIdByCode(departmentCode);
                if (departmentId == null) {
                    errors.add(rowError(rowNumber, "department_code", "Unknown department \"" + departmentCode + "\"."));
                }
            }
            Integer creditHours = null;
            if (creditValue.isEmpty()) {
                errors.add(rowError(rowNumber, "credit_hours", "Credit hours are required."));
            } else {
                try {
                    creditHours = Integer.valueOf(creditValue);
                } catch (NumberFormatException e) {
                    creditHours = null;
                }
                if (creditHours == null || creditHours < 1 || creditHours > 6) {
                    errors.add(rowError(rowNumber, "credit_hours", "Credit hours must be a whole number from 1 to 6, got \"" + creditValue + "\"."));
                }
            }

            if (!hasErrorFor(errors, rowNumber) && departmentId != null && creditHours != null) {
                seenCodes.add(code);
                Subject subject = new Subject();
                subject.setDepartmentId(departmentId);
                subject.setCode(code);
                subject.setTitle(title);
                subject.setCreditHours(creditHours);
                subjects.add(subject);
            }
        }

        if (!errors.isEmpty()) {
            return new ImportResult(0, List.of(), errors);
        }
        try {
            return insertSubjects(subjects);
        } catch (DataIntegrityViolationException e) {
            throw conflict(e);
        }
    }

    // ---------------------------------------------------- export & templates

    public String exportCsv(String type) {
        List<String> headers = headersFor(type);
        try (StringWriter out = new StringWriter(); CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT)) {
            printer.printRecord(headers);
            switch (type) {
                case USERS:
                    for (UserAccount user : transferMapper.findUsersForExport()) {
                        printer.printRecord(
                            sanitize(user.getFullName()),
                            sanitize(user.getEmail()),
                            sanitize(user.getGlobalRole().toValue()),
                            sanitize(user.getDepartmentCode() == null ? "" : user.getDepartmentCode())
                        );
                    }
                    break;
                case ENROLLMENTS:
                    for (Enrollment enrollment : transferMapper.findEnrollmentsForExport()) {
                        printer.printRecord(
                            sanitize(enrollment.getStudentId()),
                            sanitize(enrollment.getTermName()),
                            sanitize(enrollment.getSectionCode())
                        );
                    }
                    break;
                case SUBJECTS:
                    for (Subject subject : subjectMapper.find(null, null, null)) {
                        printer.printRecord(
                            sanitize(subject.getCode()),
                            sanitize(subject.getTitle()),
                            sanitize(subject.getDepartmentCode()),
                            sanitize(subject.getCreditHours())
                        );
                    }
                    break;
                default:
                    throw badType(type);
            }
            return out.toString();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not write the CSV export.");
        }
    }

    public String templateCsv(String type) {
        try (StringWriter out = new StringWriter(); CSVPrinter printer = new CSVPrinter(out, CSVFormat.DEFAULT)) {
            printer.printRecord(headersFor(type));
            return out.toString();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not write the CSV template.");
        }
    }

    // --------------------------------------------------------------- helpers

    private List<String> headersFor(String type) {
        return switch (type) {
            case USERS -> USERS_HEADERS;
            case ENROLLMENTS -> ENROLLMENT_HEADERS;
            case SUBJECTS -> SUBJECT_HEADERS;
            default -> throw badType(type);
        };
    }

    private ResponseStatusException badType(String type) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown transfer type \"" + type + "\"; use users, enrollments or subjects.");
    }

    /**
     * Reads the CSV as UTF-8 (one leading BOM is stripped) and returns the
     * data rows as plain string lists. File-level problems — unreadable
     * bytes, a header that is not exactly the expected one, no data rows,
     * too many rows — are reported as a single-row ImportResult so every
     * import answer keeps one shape.
     */
    private List<List<String>> parse(byte[] fileBytes, List<String> expectedHeaders) {
        ImportResult fileFailure = null;
        List<List<String>> rows = new ArrayList<>();
        String text = new String(fileBytes, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        try (CSVParser parser = CSVParser.parse(text, CSVFormat.DEFAULT.withIgnoreSurroundingSpaces().withIgnoreEmptyLines())) {
            List<CSVRecord> records = parser.getRecords();
            if (records.isEmpty()) {
                fileFailure = new ImportResult(0, List.of(), List.of(rowError(0, "file", "The file is empty; download the template for the expected header.")));
            } else {
                List<String> header = new ArrayList<>();
                CSVRecord first = records.get(0);
                for (int i = 0; i < first.size(); i++) {
                    header.add(first.get(i).trim());
                }
                if (!header.equals(expectedHeaders)) {
                    fileFailure = new ImportResult(
                        0,
                        List.of(),
                        List.of(
                            rowError(
                                0,
                                "file",
                                "Header must be " + String.join(",", expectedHeaders) + ", got " + String.join(",", header) + "."
                            )
                        )
                    );
                } else if (records.size() > MAX_ROWS + 1) {
                    fileFailure = new ImportResult(
                        0,
                        List.of(),
                        List.of(rowError(0, "file", "A file may hold at most " + MAX_ROWS + " rows; this one has " + (records.size() - 1) + "."))
                    );
                } else if (records.size() == 1) {
                    fileFailure = new ImportResult(0, List.of(), List.of(rowError(0, "file", "The file has a header but no data rows.")));
                } else {
                    for (int i = 1; i < records.size(); i++) {
                        List<String> row = new ArrayList<>();
                        CSVRecord record = records.get(i);
                        for (int j = 0; j < record.size(); j++) {
                            row.add(record.get(j));
                        }
                        rows.add(row);
                    }
                }
            }
        } catch (IOException e) {
            fileFailure = new ImportResult(0, List.of(), List.of(rowError(0, "file", "The file could not be read as CSV text.")));
        }
        if (fileFailure != null) {
            throw new ImportRejectedException(fileFailure);
        }
        return rows;
    }

    ImportResult insertUsers(List<UserAccount> accounts, List<ImportCredential> credentials) {
        for (UserAccount account : accounts) {
            transferMapper.insertUser(account);
        }
        return new ImportResult(accounts.size(), credentials, List.of());
    }

    ImportResult insertEnrollments(List<Enrollment> enrollments) {
        for (Enrollment enrollment : enrollments) {
            enrollmentMapper.insert(enrollment);
        }
        return new ImportResult(enrollments.size(), List.of(), List.of());
    }

    ImportResult insertSubjects(List<Subject> subjects) {
        for (Subject subject : subjects) {
            subjectMapper.insert(subject);
        }
        return new ImportResult(subjects.size(), List.of(), List.of());
    }

    /**
     * The unique keys in the database are the real duplicate guard; this
     * only turns a race between two simultaneous imports into a readable
     * 409 instead of a constraint failure. The surrounding transaction
     * rolls back, so nothing from either import is committed.
     */
    private ResponseStatusException conflict(DataIntegrityViolationException e) {
        Throwable cause = e.getMostSpecificCause();
        return new ResponseStatusException(
            HttpStatus.CONFLICT,
            "The import conflicts with existing data: " + (cause == null ? e.getMessage() : cause.getMessage())
        );
    }

    private String deriveUsername(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "";
        }
        return email.substring(0, at).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "");
    }

    /** Cryptographically random; never java.util.Random or a fixed value. */
    private String generatePassword() {
        StringBuilder mixed = new StringBuilder(PASSWORD_LENGTH);
        mixed.append(randomChar(PASSWORD_UPPER));
        mixed.append(randomChar(PASSWORD_LOWER));
        mixed.append(randomChar(PASSWORD_DIGITS));
        mixed.append(randomChar(PASSWORD_SYMBOLS));
        while (mixed.length() < PASSWORD_LENGTH) {
            mixed.append(randomChar(PASSWORD_ALL));
        }
        char[] chars = mixed.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = SECURE_RANDOM.nextInt(i + 1);
            char tmp = chars[i];
            chars[i] = chars[j];
            chars[j] = tmp;
        }
        return new String(chars);
    }

    private char randomChar(String alphabet) {
        return alphabet.charAt(SECURE_RANDOM.nextInt(alphabet.length()));
    }

    private String cell(List<String> row, int index) {
        return index < row.size() && row.get(index) != null ? row.get(index).trim() : "";
    }

    private boolean hasErrorFor(List<ImportRowError> errors, int rowNumber) {
        for (ImportRowError error : errors) {
            if (error.getRow() == rowNumber) {
                return true;
            }
        }
        return false;
    }

    private ImportRowError rowError(int row, String field, String message) {
        return new ImportRowError(row, field, message);
    }

    /**
     * Excel and Sheets evaluate a cell starting with = + - @ as a formula,
     * so a title crafted that way would run when an admin opens the export.
     * The apostrophe keeps the text literal.
     */
    private String sanitize(Object value) {
        String text = value == null ? "" : value.toString();
        if (!text.isEmpty()) {
            char first = text.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                return "'" + text;
            }
        }
        return text;
    }

    /** Carries a file-level ImportResult back to the caller without a throw. */
    private static class ImportRejectedException extends RuntimeException {

        private final ImportResult result;

        ImportRejectedException(ImportResult result) {
            super(result.getRowErrors().get(0).getMessage());
            this.result = result;
        }

        ImportResult getResult() {
            return result;
        }
    }
}