package Mini_Project;

import java.io.EOFException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

public class library {
    private static final Path DATA_FILE = Paths.get("library-data", "library-data.txt");

    public static void main(String[] args) {
        try {
            LibraryService service = new LibraryService(DATA_FILE);
            System.out.println("Library Management System");
            System.out.println("Loaded " + service.bookCount() + " book(s) and "
                    + service.memberCount() + " member(s).");
            runMenu(service);
        } catch (IOException e) {
            System.err.println("Could not load or save library data: " + e.getMessage());
        }
    }

    private static void runMenu(LibraryService service) {
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n1. Add book");
            System.out.println("2. List books");
            System.out.println("3. Search books");
            System.out.println("4. Register member");
            System.out.println("5. List members");
            System.out.println("6. Borrow book");
            System.out.println("7. Return book");
            System.out.println("8. List active loans");
            System.out.println("9. List overdue loans");
            System.out.println("0. Save and exit");

            try {
                int choice = readInt(scanner, "Choose an option: ", 0, 9);
                switch (choice) {
                    case 1:
                        addBook(scanner, service);
                        break;
                    case 2:
                        listBooks(service);
                        break;
                    case 3:
                        searchBooks(scanner, service);
                        break;
                    case 4:
                        registerMember(scanner, service);
                        break;
                    case 5:
                        listMembers(service);
                        break;
                    case 6:
                        borrowBook(scanner, service);
                        break;
                    case 7:
                        returnBook(scanner, service);
                        break;
                    case 8:
                        listLoans(service, false);
                        break;
                    case 9:
                        listLoans(service, true);
                        break;
                    case 0:
                        running = false;
                        System.out.println("Library data saved. Goodbye.");
                        break;
                    default:
                        throw new IllegalStateException("Unexpected menu choice.");
                }
            } catch (EOFException e) {
                running = false;
                System.out.println("\nInput closed. Exiting.");
            } catch (IOException | IllegalArgumentException e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }
    }

    private static void addBook(Scanner scanner, LibraryService service) throws IOException {
        String title = readRequired(scanner, "Title: ");
        String author = readRequired(scanner, "Author: ");
        int year = readInt(scanner, "Publication year: ", 0, LocalDate.now().getYear());
        int type = readInt(scanner, "Type (1 = borrowable book, 2 = reference book): ", 1, 2);
        LibraryItem book = service.addBook(title, author, year, type == 2);
        System.out.println("Added " + book.getCategory() + " with ID " + book.getId() + ".");
    }

    private static void listBooks(LibraryService service) {
        List<LibraryItem> books = service.getBooks();
        if (books.isEmpty()) {
            System.out.println("No books in the catalog.");
            return;
        }
        for (LibraryItem book : books) {
            String status = service.isBorrowed(book.getId()) ? "On loan" : "Available";
            System.out.println(book.getId() + " | " + book.getTitle() + " | "
                    + book.getAuthor() + " | " + book.getYear() + " | "
                    + book.getCategory() + " | " + status);
        }
    }

    private static void searchBooks(Scanner scanner, LibraryService service) throws EOFException {
        String query = readRequired(scanner, "Search by ID, title, or author: ");
        List<LibraryItem> matches = service.searchBooks(query);
        if (matches.isEmpty()) {
            System.out.println("No matching books found.");
            return;
        }
        for (LibraryItem book : matches) {
            String status = service.isBorrowed(book.getId()) ? "On loan" : "Available";
            System.out.println(book.getId() + " | " + book.getTitle() + " | "
                    + book.getAuthor() + " | " + book.getYear() + " | "
                    + book.getCategory() + " | " + status);
        }
    }

    private static void registerMember(Scanner scanner, LibraryService service) throws IOException {
        String name = readRequired(scanner, "Member name: ");
        int type = readInt(scanner, "Member type (1 = student, 2 = faculty): ", 1, 2);
        Member member = service.addMember(name, type == 1);
        System.out.println("Registered " + member.getType() + " member with ID "
                + member.getId() + ".");
    }

    private static void listMembers(LibraryService service) {
        List<Member> members = service.getMembers();
        if (members.isEmpty()) {
            System.out.println("No members registered.");
            return;
        }
        for (Member member : members) {
            System.out.println(member.getId() + " | " + member.getName() + " | "
                    + member.getType() + " | Active loans: "
                    + service.activeLoanCount(member.getId()) + "/" + member.getLoanLimit());
        }
    }

    private static void borrowBook(Scanner scanner, LibraryService service) throws IOException {
        String bookId = readRequired(scanner, "Book ID: ");
        String memberId = readRequired(scanner, "Member ID: ");
        Loan loan = service.borrowBook(bookId, memberId);
        System.out.println("Book checked out. Due date: " + loan.getDueDate() + ".");
    }

    private static void returnBook(Scanner scanner, LibraryService service) throws IOException {
        String bookId = readRequired(scanner, "Book ID to return: ");
        Loan loan = service.returnBook(bookId);
        System.out.println("Book returned. It was due on " + loan.getDueDate() + ".");
    }

    private static void listLoans(LibraryService service, boolean overdueOnly) {
        List<Loan> loans = overdueOnly ? service.getOverdueLoans() : service.getLoans();
        if (loans.isEmpty()) {
            System.out.println(overdueOnly ? "No overdue loans." : "No active loans.");
            return;
        }
        for (Loan loan : loans) {
            System.out.println(loan.getBookId() + " | " + loan.getBookTitle()
                    + " | Member: " + loan.getMemberName()
                    + " (" + loan.getMemberId() + ")"
                    + " | Checked out: " + loan.getCheckoutDate()
                    + " | Due: " + loan.getDueDate());
        }
    }

    private static String readRequired(Scanner scanner, String prompt) throws EOFException {
        while (true) {
            System.out.print(prompt);
            if (!scanner.hasNextLine()) {
                throw new EOFException();
            }
            String value = scanner.nextLine().trim();
            if (!value.isEmpty()) {
                return value;
            }
            System.out.println("Please enter a value.");
        }
    }

    private static int readInt(Scanner scanner, String prompt, int minimum, int maximum)
            throws EOFException {
        while (true) {
            String value = readRequired(scanner, prompt);
            try {
                int number = Integer.parseInt(value);
                if (number >= minimum && number <= maximum) {
                    return number;
                }
            } catch (NumberFormatException ignored) {
                // The user is prompted again with the accepted range.
            }
            System.out.println("Enter a whole number from " + minimum + " to " + maximum + ".");
        }
    }

    private abstract static class LibraryItem {
        private final String id;
        private final String title;
        private final String author;
        private final int year;

        LibraryItem(String id, String title, String author, int year) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.year = year;
        }

        String getId() {
            return id;
        }

        String getTitle() {
            return title;
        }

        String getAuthor() {
            return author;
        }

        int getYear() {
            return year;
        }

        abstract boolean isBorrowable();

        abstract String getCategory();
    }

    private static class Book extends LibraryItem {
        Book(String id, String title, String author, int year) {
            super(id, title, author, year);
        }

        @Override
        boolean isBorrowable() {
            return true;
        }

        @Override
        String getCategory() {
            return "Book";
        }
    }

    private static final class ReferenceBook extends Book {
        ReferenceBook(String id, String title, String author, int year) {
            super(id, title, author, year);
        }

        @Override
        boolean isBorrowable() {
            return false;
        }

        @Override
        String getCategory() {
            return "Reference book";
        }
    }

    private abstract static class Member {
        private final String id;
        private final String name;

        Member(String id, String name) {
            this.id = id;
            this.name = name;
        }

        String getId() {
            return id;
        }

        String getName() {
            return name;
        }

        abstract int getLoanLimit();

        abstract int getLoanPeriodDays();

        abstract String getType();
    }

    private static final class StudentMember extends Member {
        StudentMember(String id, String name) {
            super(id, name);
        }

        @Override
        int getLoanLimit() {
            return 3;
        }

        @Override
        int getLoanPeriodDays() {
            return 14;
        }

        @Override
        String getType() {
            return "Student";
        }
    }

    private static final class FacultyMember extends Member {
        FacultyMember(String id, String name) {
            super(id, name);
        }

        @Override
        int getLoanLimit() {
            return 10;
        }

        @Override
        int getLoanPeriodDays() {
            return 30;
        }

        @Override
        String getType() {
            return "Faculty";
        }
    }

    private static final class Loan {
        private final String bookId;
        private final String memberId;
        private final LocalDate checkoutDate;
        private final LocalDate dueDate;
        private final String bookTitle;
        private final String memberName;

        Loan(String bookId, String memberId, LocalDate checkoutDate, LocalDate dueDate,
                String bookTitle, String memberName) {
            this.bookId = bookId;
            this.memberId = memberId;
            this.checkoutDate = checkoutDate;
            this.dueDate = dueDate;
            this.bookTitle = bookTitle;
            this.memberName = memberName;
        }

        String getBookId() {
            return bookId;
        }

        String getMemberId() {
            return memberId;
        }

        LocalDate getCheckoutDate() {
            return checkoutDate;
        }

        LocalDate getDueDate() {
            return dueDate;
        }

        String getBookTitle() {
            return bookTitle;
        }

        String getMemberName() {
            return memberName;
        }
    }

    private static final class LibraryService {
        private final Map<String, LibraryItem> books = new HashMap<>();
        private final Map<String, Member> members = new HashMap<>();
        private final Map<String, Loan> loansByBookId = new HashMap<>();
        private final LibraryFileStore fileStore;

        LibraryService(Path dataFile) throws IOException {
            fileStore = new LibraryFileStore(dataFile);
            fileStore.load(books, members, loansByBookId);
        }

        int bookCount() {
            return books.size();
        }

        int memberCount() {
            return members.size();
        }

        LibraryItem addBook(String title, String author, int year, boolean reference)
                throws IOException {
            String id = nextId("B", books);
            LibraryItem book = reference
                    ? new ReferenceBook(id, title, author, year)
                    : new Book(id, title, author, year);
            books.put(id, book);
            try {
                save();
            } catch (IOException e) {
                books.remove(id);
                throw e;
            }
            return book;
        }

        Member addMember(String name, boolean student) throws IOException {
            String id = nextId("M", members);
            Member member = student ? new StudentMember(id, name) : new FacultyMember(id, name);
            members.put(id, member);
            try {
                save();
            } catch (IOException e) {
                members.remove(id);
                throw e;
            }
            return member;
        }

        List<LibraryItem> getBooks() {
            List<LibraryItem> result = new ArrayList<>(books.values());
            Collections.sort(result, Comparator.comparing(LibraryItem::getId));
            return result;
        }

        List<LibraryItem> searchBooks(String query) {
            String normalizedQuery = query.toLowerCase(Locale.ROOT);
            List<LibraryItem> result = new ArrayList<>();
            for (LibraryItem book : books.values()) {
                if (book.getId().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || book.getTitle().toLowerCase(Locale.ROOT).contains(normalizedQuery)
                        || book.getAuthor().toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
                    result.add(book);
                }
            }
            Collections.sort(result, Comparator.comparing(LibraryItem::getId));
            return result;
        }

        List<Member> getMembers() {
            List<Member> result = new ArrayList<>(members.values());
            Collections.sort(result, Comparator.comparing(Member::getId));
            return result;
        }

        boolean isBorrowed(String bookId) {
            return loansByBookId.containsKey(bookId);
        }

        int activeLoanCount(String memberId) {
            int count = 0;
            for (Loan loan : loansByBookId.values()) {
                if (loan.getMemberId().equals(memberId)) {
                    count++;
                }
            }
            return count;
        }

        Loan borrowBook(String bookId, String memberId) throws IOException {
            LibraryItem book = books.get(bookId);
            if (book == null) {
                throw new IllegalArgumentException("Book ID " + bookId + " does not exist.");
            }
            if (!book.isBorrowable()) {
                throw new IllegalArgumentException("Reference books cannot be checked out.");
            }
            if (loansByBookId.containsKey(bookId)) {
                throw new IllegalArgumentException("This book is already on loan.");
            }
            Member member = members.get(memberId);
            if (member == null) {
                throw new IllegalArgumentException("Member ID " + memberId + " does not exist.");
            }
            if (activeLoanCount(memberId) >= member.getLoanLimit()) {
                throw new IllegalArgumentException("This member has reached the loan limit of "
                        + member.getLoanLimit() + ".");
            }

            LocalDate checkoutDate = LocalDate.now();
            Loan loan = new Loan(bookId, memberId, checkoutDate,
                    checkoutDate.plusDays(member.getLoanPeriodDays()),
                    book.getTitle(), member.getName());
            loansByBookId.put(bookId, loan);
            try {
                save();
            } catch (IOException e) {
                loansByBookId.remove(bookId);
                throw e;
            }
            return loan;
        }

        Loan returnBook(String bookId) throws IOException {
            Loan loan = loansByBookId.remove(bookId);
            if (loan == null) {
                throw new IllegalArgumentException("There is no active loan for book ID "
                        + bookId + ".");
            }
            try {
                save();
            } catch (IOException e) {
                loansByBookId.put(bookId, loan);
                throw e;
            }
            return loan;
        }

        List<Loan> getLoans() {
            List<Loan> result = new ArrayList<>(loansByBookId.values());
            Collections.sort(result, Comparator.comparing(Loan::getDueDate)
                    .thenComparing(Loan::getBookId));
            return result;
        }

        List<Loan> getOverdueLoans() {
            LocalDate today = LocalDate.now();
            List<Loan> result = new ArrayList<>();
            for (Loan loan : loansByBookId.values()) {
                if (loan.getDueDate().isBefore(today)) {
                    result.add(loan);
                }
            }
            Collections.sort(result, Comparator.comparing(Loan::getDueDate)
                    .thenComparing(Loan::getBookId));
            return result;
        }

        private void save() throws IOException {
            fileStore.save(books, members, loansByBookId);
        }

        private static String nextId(String prefix, Map<String, ?> records) {
            int highest = 0;
            for (String id : records.keySet()) {
                try {
                    highest = Math.max(highest, Integer.parseInt(id.substring(prefix.length())));
                } catch (NumberFormatException | IndexOutOfBoundsException e) {
                    throw new IllegalStateException("Invalid stored ID: " + id, e);
                }
            }
            return prefix + String.format("%04d", highest + 1);
        }
    }

    private static final class LibraryFileStore {
        private final Path dataFile;

        LibraryFileStore(Path dataFile) {
            this.dataFile = dataFile;
        }

        void load(Map<String, LibraryItem> books, Map<String, Member> members,
                Map<String, Loan> loans) throws IOException {
            if (!Files.exists(dataFile)) {
                return;
            }
            List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
            for (int i = 0; i < lines.size(); i++) {
                String[] fields = lines.get(i).split("\\|", -1);
                try {
                    parseRecord(fields, books, members, loans);
                } catch (RuntimeException e) {
                    throw new IOException("Invalid data at line " + (i + 1) + ".", e);
                }
            }
            for (Loan loan : new ArrayList<>(loans.values())) {
                LibraryItem book = books.get(loan.getBookId());
                Member member = members.get(loan.getMemberId());
                if (book == null || member == null) {
                    throw new IOException("Loan refers to a missing book or member.");
                }
                if (!book.isBorrowable()) {
                    throw new IOException("A reference book cannot have an active loan.");
                }
                loans.put(loan.getBookId(), new Loan(loan.getBookId(), loan.getMemberId(),
                        loan.getCheckoutDate(), loan.getDueDate(), book.getTitle(), member.getName()));
            }
        }

        private static void parseRecord(String[] fields, Map<String, LibraryItem> books,
                Map<String, Member> members, Map<String, Loan> loans) {
            if (fields.length == 0) {
                throw new IllegalArgumentException("Empty record.");
            }
            switch (fields[0]) {
                case "BOOK":
                    requireFieldCount(fields, 6);
                    String bookId = fields[1];
                    String title = decode(fields[2]);
                    String author = decode(fields[3]);
                    int year = Integer.parseInt(fields[4]);
                    LibraryItem book;
                    if ("BOOK".equals(fields[5])) {
                        book = new Book(bookId, title, author, year);
                    } else if ("REFERENCE".equals(fields[5])) {
                        book = new ReferenceBook(bookId, title, author, year);
                    } else {
                        throw new IllegalArgumentException("Unknown book type.");
                    }
                    putUnique(books, bookId, book);
                    break;
                case "MEMBER":
                    requireFieldCount(fields, 4);
                    String memberId = fields[1];
                    String memberName = decode(fields[2]);
                    Member member;
                    if ("STUDENT".equals(fields[3])) {
                        member = new StudentMember(memberId, memberName);
                    } else if ("FACULTY".equals(fields[3])) {
                        member = new FacultyMember(memberId, memberName);
                    } else {
                        throw new IllegalArgumentException("Unknown member type.");
                    }
                    putUnique(members, memberId, member);
                    break;
                case "LOAN":
                    requireFieldCount(fields, 5);
                    Loan loan = new Loan(fields[1], fields[2],
                            LocalDate.parse(fields[3]), LocalDate.parse(fields[4]),
                            "", "");
                    putUnique(loans, fields[1], loan);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown record type.");
            }
        }

        void save(Map<String, LibraryItem> books, Map<String, Member> members,
                Map<String, Loan> loans) throws IOException {
            Path parent = dataFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }

            List<String> lines = new ArrayList<>();
            List<LibraryItem> sortedBooks = new ArrayList<>(books.values());
            Collections.sort(sortedBooks, Comparator.comparing(LibraryItem::getId));
            for (LibraryItem book : sortedBooks) {
                String type = book.isBorrowable() ? "BOOK" : "REFERENCE";
                lines.add(String.join("|", "BOOK", book.getId(), encode(book.getTitle()),
                        encode(book.getAuthor()), Integer.toString(book.getYear()), type));
            }

            List<Member> sortedMembers = new ArrayList<>(members.values());
            Collections.sort(sortedMembers, Comparator.comparing(Member::getId));
            for (Member member : sortedMembers) {
                String type = member instanceof StudentMember ? "STUDENT" : "FACULTY";
                lines.add(String.join("|", "MEMBER", member.getId(), encode(member.getName()), type));
            }

            List<Loan> sortedLoans = new ArrayList<>(loans.values());
            Collections.sort(sortedLoans, Comparator.comparing(Loan::getBookId));
            for (Loan loan : sortedLoans) {
                lines.add(String.join("|", "LOAN", loan.getBookId(), loan.getMemberId(),
                        loan.getCheckoutDate().toString(), loan.getDueDate().toString()));
            }

            Path temporaryFile = dataFile.resolveSibling(dataFile.getFileName().toString() + ".tmp");
            try {
                Files.write(temporaryFile, lines, StandardCharsets.UTF_8);
                try {
                    Files.move(temporaryFile, dataFile, StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException e) {
                    Files.move(temporaryFile, dataFile, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
        }

        private static void requireFieldCount(String[] fields, int expected) {
            if (fields.length != expected) {
                throw new IllegalArgumentException("Unexpected number of fields.");
            }
        }

        private static <T> void putUnique(Map<String, T> records, String id, T record) {
            if (id.isEmpty() || records.putIfAbsent(id, record) != null) {
                throw new IllegalArgumentException("Empty or duplicate ID.");
            }
        }

        private static String encode(String value) {
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(value.getBytes(StandardCharsets.UTF_8));
        }

        private static String decode(String value) {
            return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
        }
    }
}
