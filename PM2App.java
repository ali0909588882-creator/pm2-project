import java.awt.*;
import java.io.File;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

// Certificate Extraction Management System
public class PM2App {

    // ===== Database (Access file through JDBC / UCanAccess) =====
    static Connection con;

    static void openDatabase() throws SQLException {
        File file = new File("certificates.accdb");
        boolean isNew = !file.exists();
        String url = "jdbc:ucanaccess://" + file.getAbsolutePath();
        if (isNew) url += ";newDatabaseVersion=V2010";
        con = DriverManager.getConnection(url);
        if (isNew) {
            try (Statement st = con.createStatement()) {
                st.execute("CREATE TABLE requests (id AUTOINCREMENT PRIMARY KEY, "
                        + "student_name VARCHAR(100), phone VARCHAR(30), "
                        + "exam_year INTEGER, country VARCHAR(50), status VARCHAR(30))");
            }
        }
    }

    public static void main(String[] args) {
        try {
            openDatabase();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage());
            return;
        }
        SwingUtilities.invokeLater(() -> new LoginWindow().setVisible(true));
    }

    static void setup(JFrame frame, int width, int height) {
        frame.setSize(width, height);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
    }

    static void message(Component parent, String text) {
        JOptionPane.showMessageDialog(parent, text);
    }

    // ===== The input form, shared by Add and Edit windows =====
    static class RequestForm extends JPanel {
        JTextField name = new JTextField();
        JTextField phone = new JTextField();
        JTextField year = new JTextField();
        JTextField country = new JTextField();
        JComboBox<String> status = new JComboBox<>(new String[]{"New", "In Progress", "Delivered"});

        RequestForm() {
            super(new GridLayout(5, 2, 8, 8));
            setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            add(new JLabel("Student name:")); add(name);
            add(new JLabel("Phone:"));        add(phone);
            add(new JLabel("Exam year:"));    add(year);
            add(new JLabel("Country:"));      add(country);
            add(new JLabel("Status:"));       add(status);
        }

        // Check the data before saving it
        boolean isValidData() {
            if (name.getText().trim().isEmpty() || phone.getText().trim().isEmpty()
                    || country.getText().trim().isEmpty()) {
                message(this, "Please fill all fields");
                return false;
            }
            if (!year.getText().trim().matches("\\d{4}")) {
                message(this, "Exam year must be 4 digits");
                return false;
            }
            return true;
        }

        void fill(PreparedStatement ps) throws SQLException {
            ps.setString(1, name.getText().trim());
            ps.setString(2, phone.getText().trim());
            ps.setInt(3, Integer.parseInt(year.getText().trim()));
            ps.setString(4, country.getText().trim());
            ps.setString(5, (String) status.getSelectedItem());
        }

        void clear() {
            name.setText(""); phone.setText(""); year.setText(""); country.setText("");
            status.setSelectedIndex(0);
        }
    }

    // ===== Window 1: Login =====
    static class LoginWindow extends JFrame {
        LoginWindow() {
            super("Login");
            setup(this, 360, 180);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            JTextField user = new JTextField();
            JPasswordField pass = new JPasswordField();
            JButton login = new JButton("Login");
            JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
            panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
            panel.add(new JLabel("Username:")); panel.add(user);
            panel.add(new JLabel("Password:")); panel.add(pass);
            panel.add(new JLabel());            panel.add(login);
            add(panel);
            getRootPane().setDefaultButton(login);
            login.addActionListener(e -> {
                if (user.getText().equals("admin") && new String(pass.getPassword()).equals("1234")) {
                    new MainWindow().setVisible(true);
                    dispose();
                } else {
                    message(this, "Wrong username or password");
                }
            });
        }
    }

    // ===== Window 2: Main menu =====
    static class MainWindow extends JFrame {
        MainWindow() {
            super("Certificate Extraction System");
            setup(this, 420, 320);
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            JMenuBar bar = new JMenuBar();
            JMenu menu = new JMenu("File");
            JMenuItem about = new JMenuItem("About");
            JMenuItem exit = new JMenuItem("Exit");
            about.addActionListener(e -> message(this, "PM2 Project - Java Swing and JDBC"));
            exit.addActionListener(e -> System.exit(0));
            menu.add(about); menu.add(exit); bar.add(menu);
            setJMenuBar(bar);

            JButton add = new JButton("Add Request");
            JButton view = new JButton("View / Search Requests");
            JButton edit = new JButton("Edit / Delete Request");
            JButton report = new JButton("Statistics");
            add.addActionListener(e -> new AddWindow().setVisible(true));
            view.addActionListener(e -> new ViewWindow().setVisible(true));
            edit.addActionListener(e -> new EditWindow().setVisible(true));
            report.addActionListener(e -> new StatisticsWindow().setVisible(true));

            JPanel buttons = new JPanel(new GridLayout(4, 1, 10, 10));
            buttons.setBorder(BorderFactory.createEmptyBorder(15, 40, 20, 40));
            buttons.add(add); buttons.add(view); buttons.add(edit); buttons.add(report);
            add(new JLabel("Welcome, admin", SwingConstants.CENTER), BorderLayout.NORTH);
            add(buttons, BorderLayout.CENTER);
        }
    }

    // ===== Window 3: Add a new request =====
    static class AddWindow extends JFrame {
        AddWindow() {
            super("Add Request");
            setup(this, 420, 300);
            RequestForm form = new RequestForm();
            JButton save = new JButton("Save");
            save.addActionListener(e -> {
                if (!form.isValidData()) return;
                String sql = "INSERT INTO requests (student_name, phone, exam_year, country, status) "
                        + "VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    form.fill(ps);
                    ps.executeUpdate();
                    message(this, "Request saved");
                    form.clear();
                } catch (SQLException ex) {
                    message(this, ex.getMessage());
                }
            });
            add(form, BorderLayout.CENTER);
            add(save, BorderLayout.SOUTH);
        }
    }

    // ===== Window 4: View and search =====
    static class ViewWindow extends JFrame {
        DefaultTableModel model = new DefaultTableModel(
                new String[]{"ID", "Name", "Phone", "Year", "Country", "Status"}, 0) {
            public boolean isCellEditable(int row, int column) { return false; }
        };

        ViewWindow() {
            super("View / Search Requests");
            setup(this, 650, 350);
            JTextField search = new JTextField(20);
            JButton button = new JButton("Search");
            button.addActionListener(e -> load(search.getText().trim()));
            JPanel top = new JPanel(new FlowLayout());
            top.add(new JLabel("Name:")); top.add(search); top.add(button);
            add(top, BorderLayout.NORTH);
            add(new JScrollPane(new JTable(model)), BorderLayout.CENTER);
            load("");
        }

        void load(String text) {
            model.setRowCount(0);
            String sql = "SELECT * FROM requests WHERE student_name LIKE ? ORDER BY id";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, "%" + text + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        model.addRow(new Object[]{rs.getInt("id"), rs.getString("student_name"),
                                rs.getString("phone"), rs.getInt("exam_year"),
                                rs.getString("country"), rs.getString("status")});
                    }
                }
            } catch (SQLException ex) {
                message(this, ex.getMessage());
            }
        }
    }

    // ===== Window 5: Edit and delete =====
    static class EditWindow extends JFrame {
        int loadedId = -1; // id of the record shown in the form

        EditWindow() {
            super("Edit / Delete Request");
            setup(this, 420, 360);
            JTextField id = new JTextField(8);
            JButton load = new JButton("Load");
            JButton update = new JButton("Update");
            JButton delete = new JButton("Delete");
            RequestForm form = new RequestForm();

            load.addActionListener(e -> {
                loadedId = -1;
                form.clear();
                try (PreparedStatement ps = con.prepareStatement("SELECT * FROM requests WHERE id = ?")) {
                    ps.setInt(1, Integer.parseInt(id.getText().trim()));
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            loadedId = rs.getInt("id");
                            form.name.setText(rs.getString("student_name"));
                            form.phone.setText(rs.getString("phone"));
                            form.year.setText(String.valueOf(rs.getInt("exam_year")));
                            form.country.setText(rs.getString("country"));
                            form.status.setSelectedItem(rs.getString("status"));
                        } else {
                            message(this, "ID not found");
                        }
                    }
                } catch (NumberFormatException ex) {
                    message(this, "ID must be a number");
                } catch (SQLException ex) {
                    message(this, ex.getMessage());
                }
            });

            update.addActionListener(e -> {
                if (loadedId < 0) { message(this, "Load a request first"); return; }
                if (!form.isValidData()) return;
                String sql = "UPDATE requests SET student_name = ?, phone = ?, exam_year = ?, "
                        + "country = ?, status = ? WHERE id = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    form.fill(ps);
                    ps.setInt(6, loadedId);
                    ps.executeUpdate();
                    message(this, "Request updated");
                } catch (SQLException ex) {
                    message(this, ex.getMessage());
                }
            });

            delete.addActionListener(e -> {
                if (loadedId < 0) { message(this, "Load a request first"); return; }
                int answer = JOptionPane.showConfirmDialog(this, "Delete this request?",
                        "Confirm", JOptionPane.YES_NO_OPTION);
                if (answer != JOptionPane.YES_OPTION) return;
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM requests WHERE id = ?")) {
                    ps.setInt(1, loadedId);
                    ps.executeUpdate();
                    loadedId = -1;
                    form.clear();
                    message(this, "Request deleted");
                } catch (SQLException ex) {
                    message(this, ex.getMessage());
                }
            });

            JPanel top = new JPanel();
            top.add(new JLabel("ID:")); top.add(id); top.add(load);
            JPanel bottom = new JPanel();
            bottom.add(update); bottom.add(delete);
            add(top, BorderLayout.NORTH);
            add(form, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);
        }
    }

    // ===== Window 6: Statistics =====
    static class StatisticsWindow extends JFrame {
        StatisticsWindow() {
            super("Statistics");
            setup(this, 320, 240);
            JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));
            panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
            for (String status : new String[]{"New", "In Progress", "Delivered"}) {
                panel.add(new JLabel(status + ":"));
                panel.add(new JLabel(String.valueOf(count(status))));
            }
            add(panel);
        }

        int count(String status) {
            try (PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM requests WHERE status = ?")) {
                ps.setString(1, status);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            } catch (SQLException ex) {
                message(this, ex.getMessage());
                return 0;
            }
        }
    }
}
