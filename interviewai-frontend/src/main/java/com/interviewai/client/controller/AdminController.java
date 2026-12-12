package com.interviewai.client.controller;

import com.interviewai.client.util.AppDialog;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.interviewai.client.model.User;
import com.interviewai.client.service.AdminService;
import com.interviewai.client.service.AnalyticsService;
import com.interviewai.client.util.Routes;
import com.interviewai.client.util.SceneNavigator;
import com.interviewai.client.util.SessionContext;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class AdminController {
    
    private AdminService adminService;
    private AnalyticsService analyticsService;
    private User currentUser;

    // FXML UI Elements - KPI Cards
    @FXML private Label totalUsersLabel;
    @FXML private Label activeUsersLabel;
    @FXML private Label dailySignupsLabel;
    @FXML private Label weeklySignupsLabel;
    @FXML private Label monthlySignupsLabel;
    @FXML private Label totalCoursesLabel;
    @FXML private Label interviewsCompletedLabel;
    @FXML private Label averageScoreLabel;
    @FXML private Label mostCommonTypeLabel;
    @FXML private Label mostSelectedLangLabel;

    // Charts
    @FXML private LineChart<String, Number> signupTrendChart;
    @FXML private LineChart<String, Number> usageTrendChart;
    @FXML private PieChart interviewTypePieChart;
    @FXML private HBox typeBreakdown;
    @FXML private VBox typeLegend;
    @FXML private Label typeTotal;
    @FXML private Label typeMessage;
    @FXML private Button refreshTypes;
    @FXML private PieChart languagePieChart;

    // System Health
    @FXML private Label dbStatusLabel;
    @FXML private Label memoryUsageLabel;
    @FXML private ProgressBar memoryProgressBar;
    @FXML private Label aiResponseTimeLabel;
    @FXML private Label apiUptimeLabel;

    // Sidebar
    @FXML private AdminSidebarController adminSidebarController;

    // Other
    @FXML private Button logoutButton;
    @FXML private Label welcomeLabel;
    @FXML private VBox dashboardContainer;

    public AdminController() {
        this.adminService = new AdminService();
        this.analyticsService = new AnalyticsService();
        this.currentUser = SessionContext.getCurrentUser();
    }

    @FXML
    public void initialize() {
        // Set sidebar active page
        if (adminSidebarController != null) {
            adminSidebarController.setActivePage("dashboard");
        }

        // Set welcome message
        if (currentUser != null && welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + currentUser.getUsername() + "!");
        }

        Timeline refresh = new Timeline(new KeyFrame(Duration.minutes(1), event -> loadDashboardData()));
        refresh.setCycleCount(Timeline.INDEFINITE);
        dashboardContainer.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene == null) refresh.stop();
            else refresh.playFromStart();
        });
        loadDashboardData();
    }

    public void loadDashboardData() {
        if (refreshTypes.isDisabled()) return;
        refreshTypes.setDisable(true);
        Task<Map<String, Object>> request = new Task<>() {
            @Override protected Map<String, Object> call() {
                return analyticsService.getDashboardMetrics();
            }
        };
        request.setOnSucceeded(event -> {
            refreshTypes.setDisable(false);
            var metrics = request.getValue();
            updateKPICards(metrics);
            updateCharts(metrics);
            updateSystemHealth(metrics);
        });
        request.setOnFailed(event -> {
            refreshTypes.setDisable(false);
            typeBreakdown.setVisible(false);
            typeMessage.setText("Couldn’t load interview types. Try Refresh.");
            typeMessage.setVisible(true);
        });
        Thread worker = new Thread(request, "dashboard-analytics");
        worker.setDaemon(true);
        worker.start();
    }

    private void updateInterviewTypes(Map<String, Number> counts) {
        var entries = counts.entrySet().stream()
                .filter(e -> e.getValue() != null && e.getValue().longValue() > 0)
                .sorted(Map.Entry.comparingByKey()).toList();
        long total = entries.stream().mapToLong(e -> e.getValue().longValue()).sum();
        typeTotal.setText(Long.toString(total));
        typeBreakdown.setVisible(total > 0);
        typeMessage.setText("No interview types recorded yet.");
        typeMessage.setVisible(total == 0);
        typeLegend.getChildren().clear();
        interviewTypePieChart.getData().clear();
        int otherIndex = 0;
        for (var entry : entries) {
            String raw = entry.getKey().replace('_', ' ').strip().toLowerCase(java.util.Locale.ROOT);
            String name = raw.isEmpty() ? "Unknown" : Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
            long count = entry.getValue().longValue();
            String percent = String.format("%.1f%%", 100.0 * count / total);
            String color = switch (raw) {
                case "job" -> "#34d399";
                case "university" -> "#60a5fa";
                case "visa" -> "#b18bff";
                case "internship" -> "#fb923c";
                default -> otherIndex++ % 2 == 0 ? "#f472b6" : "#22d3ee";
            };
            var data = new PieChart.Data(name, count);
            interviewTypePieChart.getData().add(data);
            var slice = data.getNode();
            slice.setStyle("-fx-pie-color: " + color + ";");
            Label title = new Label(name);
            title.setMaxWidth(Double.MAX_VALUE);
            title.setWrapText(true);
            HBox.setHgrow(title, Priority.ALWAYS);
            Label share = new Label(percent);
            share.getStyleClass().add("type-muted");
            share.setMinWidth(48);
            var row = new HBox(6, new Circle(4, javafx.scene.paint.Color.web(color)), title,
                    new Label(Long.toString(count)), share);
            row.setAlignment(Pos.CENTER_LEFT);
            row.getStyleClass().add("type-row");
            typeLegend.getChildren().add(row);
            Tooltip.install(slice, new Tooltip(name + " • " + count + " of " + total + " (" + percent + ")"));
            slice.hoverProperty().addListener((obs, old, hover) ->
                    row.pseudoClassStateChanged(PseudoClass.getPseudoClass("highlighted"), hover));
            slice.opacityProperty().bind(javafx.beans.binding.Bindings.when(row.hoverProperty()).then(0.7).otherwise(1.0));
        }
    }

    /**
     * Update KPI card labels with metrics.
     */
    @SuppressWarnings("unchecked")
    private void updateKPICards(Map<String, Object> metrics) {
        if (totalUsersLabel != null) {
            totalUsersLabel.setText(String.valueOf(metrics.getOrDefault("totalUsers", 0)));
        }
        if (activeUsersLabel != null) {
            activeUsersLabel.setText(String.valueOf(metrics.getOrDefault("activeUsers", 0)));
        }
        if (dailySignupsLabel != null) {
            dailySignupsLabel.setText(String.valueOf(metrics.getOrDefault("dailySignups", 0)));
        }
        if (weeklySignupsLabel != null) {
            weeklySignupsLabel.setText(String.valueOf(metrics.getOrDefault("weeklySignups", 0)));
        }
        if (monthlySignupsLabel != null) {
            monthlySignupsLabel.setText(String.valueOf(metrics.getOrDefault("monthlySignups", 0)));
        }
        if (totalCoursesLabel != null) {
            totalCoursesLabel.setText(String.valueOf(metrics.getOrDefault("totalCourses", 0)));
        }
        if (interviewsCompletedLabel != null) {
            interviewsCompletedLabel.setText(String.valueOf(metrics.getOrDefault("interviewsCompleted", 0)));
        }
        if (averageScoreLabel != null) {
            double avgScore = (Double) metrics.getOrDefault("averageScore", 0.0);
            averageScoreLabel.setText(String.format("%.1f XP", avgScore));
        }
        if (mostCommonTypeLabel != null) {
            mostCommonTypeLabel.setText(String.valueOf(metrics.getOrDefault("mostCommonInterviewType", "N/A")));
        }
        if (mostSelectedLangLabel != null) {
            mostSelectedLangLabel.setText(String.valueOf(metrics.getOrDefault("mostSelectedLanguage", "N/A")));
        }
    }

    /**
     * Update charts with trend and distribution data.
     */
    @SuppressWarnings("unchecked")
    private void updateCharts(Map<String, Object> metrics) {
        // Signup Trend Line Chart
        if (signupTrendChart != null) {
            signupTrendChart.getData().clear();
            XYChart.Series<String, Number> signupSeries = new XYChart.Series<>();
            signupSeries.setName("Signups");
            
            List<Map<String, Object>> signupTrend = (List<Map<String, Object>>) metrics.get("signupTrend");
            if (signupTrend != null) {
                for (Map<String, Object> point : signupTrend) {
                    LocalDate date = LocalDate.parse(point.get("date").toString());
                    int count = (Integer) point.get("count");
                    signupSeries.getData().add(new XYChart.Data<>(date.toString(), count));
                }
            }
            signupTrendChart.getData().add(signupSeries);
        }

        // Usage Trend Line Chart
        if (usageTrendChart != null) {
            usageTrendChart.getData().clear();
            XYChart.Series<String, Number> usageSeries = new XYChart.Series<>();
            usageSeries.setName("Activity");
            
            List<Map<String, Object>> usageTrend = (List<Map<String, Object>>) metrics.get("usageTrend");
            if (usageTrend != null) {
                for (Map<String, Object> point : usageTrend) {
                    LocalDate date = LocalDate.parse(point.get("date").toString());
                    int count = (Integer) point.get("count");
                    usageSeries.getData().add(new XYChart.Data<>(date.toString(), count));
                }
            }
            usageTrendChart.getData().add(usageSeries);
        }

        updateInterviewTypes((Map<String, Number>) metrics.getOrDefault("interviewTypeDistribution", Map.of()));

        if (languagePieChart != null) {
            Map<String, Integer> langDistribution = (Map<String, Integer>) metrics.get("languageDistribution");
            if (langDistribution != null) {
                ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
                for (Map.Entry<String, Integer> entry : langDistribution.entrySet()) {
                    pieData.add(new PieChart.Data(entry.getKey(), entry.getValue()));
                }
                languagePieChart.setData(pieData);
            }
        }
    }

    /**
     * Update system health indicators.
     */
    @SuppressWarnings("unchecked")
    private void updateSystemHealth(Map<String, Object> metrics) {
        Map<String, Object> health = (Map<String, Object>) metrics.get("systemHealth");
        if (health == null) return;

        if (dbStatusLabel != null) {
            String dbStatus = (String) health.getOrDefault("dbConnectionStatus", "Unknown");
            dbStatusLabel.setText(dbStatus);
            dbStatusLabel.setStyle(dbStatus.equals("Healthy") ? "-fx-text-fill: #27ae60;" : "-fx-text-fill: #e74c3c;");
        }
        if (memoryUsageLabel != null) {
            memoryUsageLabel.setText((String) health.getOrDefault("memoryUsage", "N/A"));
        }
        if (memoryProgressBar != null) {
            int memPercent = (Integer) health.getOrDefault("memoryPercent", 0);
            memoryProgressBar.setProgress(memPercent / 100.0);
        }
        if (aiResponseTimeLabel != null) {
            aiResponseTimeLabel.setText((String) health.getOrDefault("aiResponseTime", "N/A"));
        }
        if (apiUptimeLabel != null) {
            apiUptimeLabel.setText((String) health.getOrDefault("apiUptime", "N/A"));
        }
    }

    @FXML
    public void onRefresh(ActionEvent event) {
        loadDashboardData();
    }

    // ==================== User Management Methods ====================

    public boolean login(String username, String password) {
        User user = adminService.login(username, password);
        if (user != null) {
            this.currentUser = user;
            return true;
        }
        return false;
    }

    public void createAdmin(String username, String email, String password, String role) {
        if (currentUser != null && currentUser.hasPermission("manage_users")) {
            boolean success = adminService.createAdmin(username, email, password, role);
            if (success) {
                showAlert("Success", "Admin created successfully.");
            } else {
                showAlert("Error", "Failed to create admin.");
            }
        } else {
            showAlert("Access Denied", "You do not have permission to perform this action.");
        }
    }

    public java.util.List<User> getAllUsers() {
        if (currentUser != null && currentUser.hasPermission("manage_users")) {
            return adminService.getAllUsers();
        }
        return new java.util.ArrayList<>();
    }

    public boolean updateUserRole(User user, String newRole) {
        if (currentUser != null && currentUser.hasPermission("manage_users")) {
            return adminService.updateAdminRole(user.getId(), newRole);
        }
        return false;
    }

    public boolean toggleUserStatus(User user) {
        if (currentUser != null && currentUser.hasPermission("manage_users")) {
            return adminService.toggleAdminAccess(user.getId(), !user.isActive());
        }
        return false;
    }

    public boolean resetUserPassword(User user, String newPassword) {
        if (currentUser != null && currentUser.hasPermission("manage_users")) {
            return adminService.resetPassword(user.getId(), newPassword);
        }
        return false;
    }

    private void showAlert(String title, String content) {
        AppDialog.message(totalUsersLabel, Alert.AlertType.INFORMATION, title, content).showAndWait();
    }
}
