package airport;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

public class TablePanel extends JPanel {
    private final String tableName;
    private final DefaultTableModel model = new DefaultTableModel() {
        public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JTextField search = new JTextField(18);
    private int[] types;

    public TablePanel(String tableName) {
        this.tableName = tableName;
        setLayout(new BorderLayout());

        JPanel top = new JPanel();
        top.add(new JLabel("Поиск:"));
        top.add(search);
        add(top, BorderLayout.NORTH);

        JPanel buttons = new JPanel();
        JButton add = new JButton("Добавить");
        JButton edit = new JButton("Редактировать");
        JButton delete = new JButton("Удалить");
        JButton refresh = new JButton("Обновить");
        buttons.add(add);
        buttons.add(edit);
        buttons.add(delete);
        buttons.add(refresh);
        add(buttons, BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(new TableRowSorter<>(model));
        add(new JScrollPane(table), BorderLayout.CENTER);

        add.addActionListener(e -> editRecord(false));
        edit.addActionListener(e -> editRecord(true));
        delete.addActionListener(e -> deleteRecord());
        refresh.addActionListener(e -> refresh());
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
    }

    private void filter() {
        TableRowSorter<DefaultTableModel> sorter = (TableRowSorter<DefaultTableModel>) table.getRowSorter();
        String text = search.getText();
        sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?iu)" + text));
    }

    public void refresh() {
        try (Connection c = DatabaseConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM " + tableName)) {
            ResultSetMetaData meta = rs.getMetaData();
            int n = meta.getColumnCount();
            String[] columns = new String[n];
            types = new int[n];
            for (int i = 0; i < n; i++) {
                columns[i] = meta.getColumnName(i + 1);
                types[i] = meta.getColumnType(i + 1);
            }
            model.setRowCount(0);
            model.setColumnIdentifiers(columns);
            while (rs.next()) {
                Object[] row = new Object[n];
                for (int i = 0; i < n; i++) row[i] = rs.getObject(i + 1);
                model.addRow(row);
            }
            filter();
        } catch (SQLException e) {
            error(e);
        }
    }

    private int selectedRow() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Выберите запись в таблице.");
            return -1;
        }
        return table.convertRowIndexToModel(row);
    }

    private void editRecord(boolean editing) {
        int n = model.getColumnCount();
        if (n == 0) {
            JOptionPane.showMessageDialog(this, "Сначала загрузите таблицу.");
            return;
        }
        int row = editing ? selectedRow() : -1;
        if (editing && row < 0) return;

        Object key = editing ? model.getValueAt(row, 0) : null;
        if (editing && key == null) {
            JOptionPane.showMessageDialog(this, "У записи нет идентификатора.");
            return;
        }

        JPanel form = new JPanel(new GridLayout(n, 2, 8, 8));
        JTextField[] fields = new JTextField[n];
        for (int i = 0; i < n; i++) {
            Object old = editing ? model.getValueAt(row, i) : null;
            fields[i] = new JTextField(old == null ? "" : old.toString(), 22);
            String suffix = types[i] == Types.DATE ? " (ГГГГ-ММ-ДД)" : "";
            form.add(new JLabel(model.getColumnName(i) + suffix));
            form.add(fields[i]);
        }
        if (editing) fields[0].setEditable(false);

        while (JOptionPane.showConfirmDialog(this, form,
                editing ? "Редактирование" : "Добавление",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                Object[] values = new Object[n];
                for (int i = 0; i < n; i++) values[i] = value(fields[i].getText(), i);
                save(editing, key, values);
                refresh();
                return;
            } catch (IllegalArgumentException | SQLException e) {
                error(e);
            }
        }
    }

    private void save(boolean editing, Object key, Object[] values) throws SQLException {
        int n = values.length;
        try (Connection c = DatabaseConnection.getConnection()) {
            String sql;
            if (editing) {
                StringBuilder sb = new StringBuilder("UPDATE " + tableName + " SET ");
                for (int i = 1; i < n; i++) {
                    if (i > 1) sb.append(", ");
                    sb.append(model.getColumnName(i)).append(" = ?");
                }
                sb.append(" WHERE ").append(model.getColumnName(0)).append(" = ?");
                sql = sb.toString();
            } else {
                StringBuilder sb = new StringBuilder("INSERT INTO " + tableName + " (");
                for (int i = 0; i < n; i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(model.getColumnName(i));
                }
                sb.append(") VALUES (");
                for (int i = 0; i < n; i++) {
                    if (i > 0) sb.append(", ");
                    sb.append("?");
                }
                sb.append(")");
                sql = sb.toString();
            }

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                int p = 1;
                for (int i = editing ? 1 : 0; i < n; i++) ps.setObject(p++, values[i]);
                if (editing) ps.setObject(p, key);
                ps.executeUpdate();
            }
        }
    }

    private Object value(String text, int col) {
        text = text.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("Заполните поле «" + model.getColumnName(col) + "».");
        }
        try {
            if (types[col] == Types.INTEGER || types[col] == Types.SMALLINT || types[col] == Types.TINYINT) {
                return Integer.parseInt(text);
            }
            if (types[col] == Types.DATE) {
                return Date.valueOf(LocalDate.parse(text));
            }
            return text;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Неверное значение поля «" + model.getColumnName(col) + "».");
        }
    }

    private void deleteRecord() {
        int row = selectedRow();
        if (row < 0) return;
        Object key = model.getValueAt(row, 0);
        if (key == null) {
            JOptionPane.showMessageDialog(this, "У записи нет идентификатора.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Удалить выбранную запись?", "Удаление",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "DELETE FROM " + tableName + " WHERE " + model.getColumnName(0) + " = ?")) {
            ps.setObject(1, key);
            ps.executeUpdate();
        } catch (SQLException e) {
            error(e);
            return;
        }
        refresh();
    }

    private void error(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
    }
}