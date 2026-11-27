package airport;

import javax.swing.*;

public class MainFrame extends JFrame {
    public MainFrame() {
        super("Аэропорт");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Рейсы", new TablePanel("рейс"));
        tabs.addTab("Пассажиры", new TablePanel("пассажир"));
        tabs.addTab("Билеты", new TablePanel("билет"));
        tabs.addTab("Самолёты", new TablePanel("самолет"));
        tabs.addTab("Аэропорты", new TablePanel("аэропорт"));
        tabs.addTab("Экипаж", new TablePanel("экипаж"));
        tabs.addTab("Состав рейса", new TablePanel("состав_рейса"));
        add(tabs);

        tabs.addChangeListener(e -> ((TablePanel) tabs.getSelectedComponent()).refresh());
        SwingUtilities.invokeLater(() -> ((TablePanel) tabs.getSelectedComponent()).refresh());
    }
}
