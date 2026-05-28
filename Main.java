import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class Main extends JFrame {
    private static final Path DATA_DIR = Path.of("data");
    private static final Path BOOKS_FILE = DATA_DIR.resolve("books.txt");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.txt");
    private static final Path ISSUES_FILE = DATA_DIR.resolve("issues.txt");
    private static final int BORROW_DAYS = 7;
    private static final int FINE_PER_DAY = 5;

    private final DefaultTableModel booksModel = new DefaultTableModel(new String[]{"ID", "Title", "Author", "Total", "Available"}, 0);
    private final DefaultTableModel usersModel = new DefaultTableModel(new String[]{"ID", "Name", "Phone"}, 0);
    private final DefaultTableModel issuesModel = new DefaultTableModel(new String[]{"Issue ID", "Book", "User", "Issue Date", "Due Date", "Return Date", "Status", "Fine"}, 0);

    private JTextField bookTitleField;
    private JTextField bookAuthorField;
    private JTextField bookCopiesField;
    private JTextField userNameField;
    private JTextField userPhoneField;
    private JTextField issueBookIdField;
    private JTextField issueUserIdField;
    private JTextField returnBookIdField;
    private JTextField returnUserIdField;
    private JTextField searchField;
    private JLabel summaryLabel;

    public Main() {
        setTitle("Library Management System");
        setSize(950, 620);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Books", createBooksPanel());
        tabs.addTab("Users", createUsersPanel());
        tabs.addTab("Issue Book", createIssuePanel());
        tabs.addTab("Return Book", createReturnPanel());
        tabs.addTab("Records", createRecordsPanel());

        summaryLabel = new JLabel(" ");
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        add(summaryLabel, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        refreshAll();
    }

    public static void main(String[] args) {
        try {
            createDefaultFiles();
            SwingUtilities.invokeLater(() -> new Main().setVisible(true));
        } catch (IOException e) {
            JOptionPane.showMessageDialog(null, "File error: " + e.getMessage());
        }
    }

    private JPanel createBooksPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(2, 5, 8, 8));
        bookTitleField = new JTextField();
        bookAuthorField = new JTextField();
        bookCopiesField = new JTextField();
        searchField = new JTextField();

        JButton addButton = new JButton("Add Book");
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Show All");

        addButton.addActionListener(e -> addBook());
        searchButton.addActionListener(e -> refreshBooks(searchField.getText()));
        clearButton.addActionListener(e -> {
            searchField.setText("");
            refreshBooks("");
        });

        form.add(new JLabel("Title"));
        form.add(new JLabel("Author"));
        form.add(new JLabel("Copies"));
        form.add(new JLabel("Search"));
        form.add(new JLabel(""));
        form.add(bookTitleField);
        form.add(bookAuthorField);
        form.add(bookCopiesField);
        form.add(searchField);

        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 6));
        buttons.add(addButton);
        buttons.add(searchButton);
        buttons.add(clearButton);
        form.add(buttons);

        JTable table = new JTable(booksModel);
        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JPanel form = new JPanel(new GridLayout(2, 3, 8, 8));
        userNameField = new JTextField();
        userPhoneField = new JTextField();
        JButton addButton = new JButton("Register User");
        addButton.addActionListener(e -> registerUser());

        form.add(new JLabel("Name"));
        form.add(new JLabel("Phone"));
        form.add(new JLabel(""));
        form.add(userNameField);
        form.add(userPhoneField);
        form.add(addButton);

        JTable table = new JTable(usersModel);
        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel createIssuePanel() {
        JPanel panel = new JPanel(new GridLayout(5, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 120, 40, 120));

        issueBookIdField = new JTextField();
        issueUserIdField = new JTextField();
        JButton issueButton = new JButton("Issue Book");
        issueButton.addActionListener(e -> issueBook());

        panel.add(new JLabel("Book ID"));
        panel.add(issueBookIdField);
        panel.add(new JLabel("User ID"));
        panel.add(issueUserIdField);
        panel.add(new JLabel("Borrow Days"));
        panel.add(new JLabel(String.valueOf(BORROW_DAYS)));
        panel.add(new JLabel(""));
        panel.add(issueButton);
        return panel;
    }

    private JPanel createReturnPanel() {
        JPanel panel = new JPanel(new GridLayout(4, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(40, 120, 40, 120));

        returnBookIdField = new JTextField();
        returnUserIdField = new JTextField();
        JButton returnButton = new JButton("Return Book");
        returnButton.addActionListener(e -> returnBook());

        panel.add(new JLabel("Book ID"));
        panel.add(returnBookIdField);
        panel.add(new JLabel("User ID"));
        panel.add(returnUserIdField);
        panel.add(new JLabel("Fine Rule"));
        panel.add(new JLabel("Rs. " + FINE_PER_DAY + " per late day"));
        panel.add(new JLabel(""));
        panel.add(returnButton);
        return panel;
    }

    private JPanel createRecordsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JTable table = new JTable(issuesModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void addBook() {
        try {
            String title = required(bookTitleField, "Book title");
            String author = required(bookAuthorField, "Author");
            int copies = parsePositive(bookCopiesField.getText(), "Copies");

            List<Book> books = loadBooks();
            books.add(new Book(nextBookId(books), title, author, copies, copies));
            saveBooks(books);

            bookTitleField.setText("");
            bookAuthorField.setText("");
            bookCopiesField.setText("");
            refreshAll();
            message("Book added successfully.");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void registerUser() {
        try {
            String name = required(userNameField, "User name");
            String phone = required(userPhoneField, "Phone number");

            List<User> users = loadUsers();
            users.add(new User(nextUserId(users), name, phone));
            saveUsers(users);

            userNameField.setText("");
            userPhoneField.setText("");
            refreshAll();
            message("User registered successfully.");
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void issueBook() {
        try {
            int bookId = parsePositive(issueBookIdField.getText(), "Book ID");
            int userId = parsePositive(issueUserIdField.getText(), "User ID");

            List<Book> books = loadBooks();
            List<User> users = loadUsers();
            List<Issue> issues = loadIssues();

            Book book = findBook(books, bookId);
            User user = findUser(users, userId);

            if (book == null) {
                throw new Exception("Book not found.");
            }
            if (user == null) {
                throw new Exception("User not found.");
            }
            if (book.availableCopies <= 0) {
                throw new Exception("Book is not available.");
            }

            book.availableCopies--;
            LocalDate issueDate = LocalDate.now();
            LocalDate dueDate = issueDate.plusDays(BORROW_DAYS);
            issues.add(new Issue(nextIssueId(issues), bookId, userId, issueDate, dueDate, "NA", "Not Returned", 0));

            saveBooks(books);
            saveIssues(issues);

            issueBookIdField.setText("");
            issueUserIdField.setText("");
            refreshAll();
            message("Book issued successfully. Due date: " + dueDate);
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void returnBook() {
        try {
            int bookId = parsePositive(returnBookIdField.getText(), "Book ID");
            int userId = parsePositive(returnUserIdField.getText(), "User ID");

            List<Book> books = loadBooks();
            List<Issue> issues = loadIssues();
            Issue issue = null;

            for (Issue item : issues) {
                if (item.bookId == bookId && item.userId == userId && item.status.equals("Not Returned")) {
                    issue = item;
                    break;
                }
            }

            if (issue == null) {
                throw new Exception("This user has not borrowed this book.");
            }

            LocalDate today = LocalDate.now();
            long lateDays = Math.max(0, ChronoUnit.DAYS.between(issue.dueDate, today));
            double fine = lateDays * FINE_PER_DAY;

            issue.returnDate = today.toString();
            issue.status = "Returned";
            issue.fine = fine;

            Book book = findBook(books, bookId);
            if (book != null) {
                book.availableCopies++;
            }

            saveBooks(books);
            saveIssues(issues);

            returnBookIdField.setText("");
            returnUserIdField.setText("");
            refreshAll();
            message("Book returned successfully. Fine: Rs. " + fine);
        } catch (Exception e) {
            error(e.getMessage());
        }
    }

    private void refreshAll() {
        refreshBooks("");
        refreshUsers();
        refreshIssues();
        refreshSummary();
    }

    private void refreshBooks(String searchText) {
        try {
            booksModel.setRowCount(0);
            String search = searchText == null ? "" : searchText.toLowerCase();
            for (Book book : loadBooks()) {
                if (book.title.toLowerCase().contains(search) || book.author.toLowerCase().contains(search)) {
                    booksModel.addRow(new Object[]{book.id, book.title, book.author, book.totalCopies, book.availableCopies});
                }
            }
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    private void refreshUsers() {
        try {
            usersModel.setRowCount(0);
            for (User user : loadUsers()) {
                usersModel.addRow(new Object[]{user.id, user.name, user.phone});
            }
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    private void refreshIssues() {
        try {
            issuesModel.setRowCount(0);
            List<Book> books = loadBooks();
            List<User> users = loadUsers();
            for (Issue issue : loadIssues()) {
                Book book = findBook(books, issue.bookId);
                User user = findUser(users, issue.userId);
                issuesModel.addRow(new Object[]{
                        issue.id,
                        book == null ? issue.bookId : book.title,
                        user == null ? issue.userId : user.name,
                        issue.issueDate,
                        issue.dueDate,
                        issue.returnDate,
                        issue.status,
                        "Rs. " + issue.fine
                });
            }
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    private void refreshSummary() {
        try {
            int bookCount = loadBooks().size();
            int userCount = loadUsers().size();
            int borrowedCount = 0;
            double totalFine = 0;

            for (Issue issue : loadIssues()) {
                if (issue.status.equals("Not Returned")) {
                    borrowedCount++;
                }
                totalFine += issue.fine;
            }

            summaryLabel.setText("Books: " + bookCount + "   Users: " + userCount + "   Borrowed: " + borrowedCount + "   Total Fine: Rs. " + totalFine);
        } catch (IOException e) {
            error(e.getMessage());
        }
    }

    private static void createDefaultFiles() throws IOException {
        Files.createDirectories(DATA_DIR);
        if (!Files.exists(BOOKS_FILE)) {
            Files.write(BOOKS_FILE, List.of(
                    "1|Java Programming|Herbert Schildt|4|4",
                    "2|Database Management System|Raghu Ramakrishnan|3|3"
            ), StandardCharsets.UTF_8);
        }
        if (!Files.exists(USERS_FILE)) {
            Files.write(USERS_FILE, List.of("1|Anu Sharma|9876543210"), StandardCharsets.UTF_8);
        }
        if (!Files.exists(ISSUES_FILE)) {
            Files.write(ISSUES_FILE, new ArrayList<>(), StandardCharsets.UTF_8);
        }
    }

    private static List<Book> loadBooks() throws IOException {
        List<Book> books = new ArrayList<>();
        for (String line : Files.readAllLines(BOOKS_FILE, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                String[] p = line.split("\\|");
                books.add(new Book(Integer.parseInt(p[0]), p[1], p[2], Integer.parseInt(p[3]), Integer.parseInt(p[4])));
            }
        }
        return books;
    }

    private static void saveBooks(List<Book> books) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Book book : books) {
            lines.add(book.id + "|" + clean(book.title) + "|" + clean(book.author) + "|" + book.totalCopies + "|" + book.availableCopies);
        }
        Files.write(BOOKS_FILE, lines, StandardCharsets.UTF_8);
    }

    private static List<User> loadUsers() throws IOException {
        List<User> users = new ArrayList<>();
        for (String line : Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                String[] p = line.split("\\|");
                users.add(new User(Integer.parseInt(p[0]), p[1], p[2]));
            }
        }
        return users;
    }

    private static void saveUsers(List<User> users) throws IOException {
        List<String> lines = new ArrayList<>();
        for (User user : users) {
            lines.add(user.id + "|" + clean(user.name) + "|" + clean(user.phone));
        }
        Files.write(USERS_FILE, lines, StandardCharsets.UTF_8);
    }

    private static List<Issue> loadIssues() throws IOException {
        List<Issue> issues = new ArrayList<>();
        for (String line : Files.readAllLines(ISSUES_FILE, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                String[] p = line.split("\\|");
                issues.add(new Issue(
                        Integer.parseInt(p[0]),
                        Integer.parseInt(p[1]),
                        Integer.parseInt(p[2]),
                        LocalDate.parse(p[3]),
                        LocalDate.parse(p[4]),
                        p[5],
                        p[6],
                        Double.parseDouble(p[7])
                ));
            }
        }
        return issues;
    }

    private static void saveIssues(List<Issue> issues) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Issue issue : issues) {
            lines.add(issue.id + "|" + issue.bookId + "|" + issue.userId + "|" + issue.issueDate + "|" + issue.dueDate + "|" + issue.returnDate + "|" + issue.status + "|" + issue.fine);
        }
        Files.write(ISSUES_FILE, lines, StandardCharsets.UTF_8);
    }

    private static Book findBook(List<Book> books, int id) {
        for (Book book : books) {
            if (book.id == id) {
                return book;
            }
        }
        return null;
    }

    private static User findUser(List<User> users, int id) {
        for (User user : users) {
            if (user.id == id) {
                return user;
            }
        }
        return null;
    }

    private static int nextBookId(List<Book> books) {
        int next = 1;
        for (Book book : books) {
            next = Math.max(next, book.id + 1);
        }
        return next;
    }

    private static int nextUserId(List<User> users) {
        int next = 1;
        for (User user : users) {
            next = Math.max(next, user.id + 1);
        }
        return next;
    }

    private static int nextIssueId(List<Issue> issues) {
        int next = 1;
        for (Issue issue : issues) {
            next = Math.max(next, issue.id + 1);
        }
        return next;
    }

    private static String required(JTextField field, String name) throws Exception {
        String value = field.getText().trim();
        if (value.isEmpty()) {
            throw new Exception(name + " is required.");
        }
        return value;
    }

    private static int parsePositive(String text, String name) throws Exception {
        try {
            int value = Integer.parseInt(text.trim());
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw new Exception(name + " must be a positive number.");
    }

    private static String clean(String text) {
        return text.replace("|", "/");
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }

    private void error(String text) {
        JOptionPane.showMessageDialog(this, text, "Error", JOptionPane.ERROR_MESSAGE);
    }

    static class Book {
        int id;
        String title;
        String author;
        int totalCopies;
        int availableCopies;

        Book(int id, String title, String author, int totalCopies, int availableCopies) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.totalCopies = totalCopies;
            this.availableCopies = availableCopies;
        }
    }

    static class User {
        int id;
        String name;
        String phone;

        User(int id, String name, String phone) {
            this.id = id;
            this.name = name;
            this.phone = phone;
        }
    }

    static class Issue {
        int id;
        int bookId;
        int userId;
        LocalDate issueDate;
        LocalDate dueDate;
        String returnDate;
        String status;
        double fine;

        Issue(int id, int bookId, int userId, LocalDate issueDate, LocalDate dueDate, String returnDate, String status, double fine) {
            this.id = id;
            this.bookId = bookId;
            this.userId = userId;
            this.issueDate = issueDate;
            this.dueDate = dueDate;
            this.returnDate = returnDate;
            this.status = status;
            this.fine = fine;
        }
    }
}
