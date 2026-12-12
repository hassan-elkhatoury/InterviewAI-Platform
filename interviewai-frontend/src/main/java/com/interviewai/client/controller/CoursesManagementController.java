package com.interviewai.client.controller;

import com.interviewai.client.util.AppDialog;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

import com.interviewai.client.api.CourseManagementGateway;
import com.interviewai.client.model.CourseManagementDTO;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

/**
 * Controller for the Admin Courses Management page.
 * Provides functionality to view, search, filter, and manage all courses.
 */
public class CoursesManagementController implements Initializable {

    // Sidebar controller (injected via fx:include)
    @FXML private AdminSidebarController adminSidebarController;

    // Header statistics
    @FXML private Label totalCoursesLabel;
    @FXML private Label activeCoursesLabel;
    @FXML private Label completedCoursesLabel;
    @FXML private Label inProgressCoursesLabel;
    @FXML private Label avgCompletionLabel;

    // Table count badge
    @FXML private Label tableCountBadge;

    // Search and filter controls
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Button searchBtn;
    @FXML private Button resetBtn;
    @FXML private Button refreshBtn;

    // Table view
    @FXML private TableView<CourseManagementDTO> coursesTable;
    @FXML private TableColumn<CourseManagementDTO, Integer> idColumn;
    @FXML private TableColumn<CourseManagementDTO, String> titleColumn;
    @FXML private TableColumn<CourseManagementDTO, String> userColumn;
    @FXML private TableColumn<CourseManagementDTO, String> statusColumn;
    @FXML private TableColumn<CourseManagementDTO, String> progressColumn;
    @FXML private TableColumn<CourseManagementDTO, Integer> chaptersColumn;
    @FXML private TableColumn<CourseManagementDTO, Integer> questionsColumn;
    @FXML private TableColumn<CourseManagementDTO, String> createdColumn;
    @FXML private TableColumn<CourseManagementDTO, Void> actionsColumn;

    // Pagination
    @FXML private Label pageInfoLabel;

    // Data
    private final CourseManagementGateway courseGateway = new CourseManagementGateway();
    private final ObservableList<CourseManagementDTO> coursesList = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Set sidebar active page
        if (adminSidebarController != null) {
            adminSidebarController.setActivePage("courses");
        }

        // Initialize table columns
        setupTableColumns();

        // Load status filter options
        setupStatusFilter();

        // Load initial data
        loadCourses();
        loadStatistics();

        // Setup search listener
        if (searchField != null) {
            searchField.setOnAction(e -> onSearch());
        }
    }

    private void setupTableColumns() {
        // ID Column
        if (idColumn != null) {
            idColumn.setCellValueFactory(cellData -> 
                new SimpleIntegerProperty(cellData.getValue().getId()).asObject());
        }

        // Title Column
        if (titleColumn != null) {
            titleColumn.setCellFactory(column -> new TableCell<>() {
                { setWrapText(true); }

                @Override
                protected void updateItem(String title, boolean empty) {
                    super.updateItem(title, empty);
                    setText(empty ? null : title);
                }
            });
            titleColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getCourseTitle()));
        }

        // User Column (username + email)
        if (userColumn != null) {
            userColumn.setCellValueFactory(cellData -> {
                CourseManagementDTO course = cellData.getValue();
                String display = course.getUsername();
                if (course.getUserEmail() != null && !course.getUserEmail().isEmpty()) {
                    display += "\n" + course.getUserEmail();
                }
                return new SimpleStringProperty(display);
            });
        }

        // Status Column with styled badges
            if (statusColumn != null) {
                statusColumn.setCellValueFactory(cellData ->
                        new SimpleStringProperty(cellData.getValue().getStatus()));

                statusColumn.setCellFactory(column -> new TableCell<>() {

                    private final Label statusLabel = new Label();
                    private final HBox wrapper = new HBox(statusLabel);

                    {
                        wrapper.setAlignment(Pos.CENTER_LEFT);
                    }

                    @Override
                    protected void updateItem(String status, boolean empty) {
                        super.updateItem(status, empty);

                        if (empty || status == null) {
                            setGraphic(null);
                            setText(null);
                        } else {
                            statusLabel.setText(status);

                            String baseStyle =
                                    "-fx-font-size: 9px;" +
                                    "-fx-font-weight: bold;" +
                                    "-fx-padding: 4 10;" +
                                    "-fx-background-radius: 12;";

                            switch (status.toUpperCase()) {
                                case "ACTIVE":
                                    statusLabel.setStyle(baseStyle +
                                            "-fx-text-fill: #22C55E;" +
                                            "-fx-background-color: rgba(34,197,94,0.15);");
                                    break;

                                case "COMPLETE":
                                case "COMPLETED":
                                    statusLabel.setStyle(baseStyle +
                                            "-fx-text-fill: #3B82F6;" +
                                            "-fx-background-color: rgba(59,130,246,0.15);");
                                    break;

                                case "ARCHIVED":
                                    statusLabel.setStyle(baseStyle +
                                            "-fx-text-fill: #aab9cc;" +
                                            "-fx-background-color: rgba(107,114,128,0.15);");
                                    break;

                                default:
                                    statusLabel.setStyle(baseStyle +
                                            "-fx-text-fill: #F59E0B;" +
                                            "-fx-background-color: rgba(245,158,11,0.15);");
                            }

                            setGraphic(wrapper); 
                            setText(null);       
                        }
                    }
                });
            }


        // Progress Column
        if (progressColumn != null) {
            progressColumn.setCellValueFactory(cellData -> {
                CourseManagementDTO course = cellData.getValue();
                return new SimpleStringProperty(course.getProgressDisplay() + " (" + course.getFormattedCompletion() + ")");
            });
        }

        // Chapters Column
        if (chaptersColumn != null) {
            chaptersColumn.setCellValueFactory(cellData -> 
                new SimpleIntegerProperty(cellData.getValue().getChaptersCount()).asObject());
        }

        // Questions Column
        if (questionsColumn != null) {
            questionsColumn.setCellValueFactory(cellData -> 
                new SimpleIntegerProperty(cellData.getValue().getQuestionsCount()).asObject());
        }

        // Created Date Column
        if (createdColumn != null) {
            createdColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getFormattedDate()));
        }

        actionsColumn.setCellFactory(column -> new ViewButtonCell<>("View course", this::onViewCourse));
        coursesTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var width = coursesTable.widthProperty();
        idColumn.visibleProperty().bind(width.greaterThanOrEqualTo(980));
        chaptersColumn.visibleProperty().bind(width.greaterThanOrEqualTo(910));
        questionsColumn.visibleProperty().bind(width.greaterThanOrEqualTo(830));
        createdColumn.visibleProperty().bind(width.greaterThanOrEqualTo(740));
        userColumn.visibleProperty().bind(width.greaterThanOrEqualTo(610));
        progressColumn.visibleProperty().bind(width.greaterThanOrEqualTo(470));
        statusColumn.visibleProperty().bind(width.greaterThanOrEqualTo(365));
        coursesTable.setItems(coursesList);
    }

    private void setupStatusFilter() {
        if (statusFilter != null) {
            ObservableList<String> options = FXCollections.observableArrayList();
            options.add("All Statuses");
            
            // Get distinct statuses from database
            List<String> statuses = courseGateway.getDistinctStatuses();
            options.addAll(statuses);
            
            statusFilter.setItems(options);
            statusFilter.getSelectionModel().selectFirst();
            
            // Add listener for filter changes
            statusFilter.setOnAction(e -> applyFilters());
        }
    }

    private void loadCourses() {
        coursesList.clear();
        List<CourseManagementDTO> courses = courseGateway.getAllCourses();
        coursesList.addAll(courses);
        updatePageInfo();
    }

    private void loadStatistics() {
        int[] stats = courseGateway.getCourseStatistics();
        
        if (totalCoursesLabel != null) {
            totalCoursesLabel.setText(String.valueOf(stats[0]));
        }
        if (activeCoursesLabel != null) {
            activeCoursesLabel.setText(String.valueOf(stats[1]));
        }
        if (completedCoursesLabel != null) {
            completedCoursesLabel.setText(String.valueOf(stats[2]));
        }
        if (inProgressCoursesLabel != null) {
            // Calculate in-progress as total - active - completed
            int inProgress = stats[0] - stats[1] - stats[2];
            inProgressCoursesLabel.setText(String.valueOf(Math.max(0, inProgress)));
        }
        if (avgCompletionLabel != null) {
            // Calculate average completion percentage
            avgCompletionLabel.setText(stats[5] + "%");
        }
    }

    private void updatePageInfo() {
        if (pageInfoLabel != null) {
            pageInfoLabel.setText("Showing " + coursesList.size() + " courses");
        }
        if (tableCountBadge != null) {
            tableCountBadge.setText(String.valueOf(coursesList.size()));
        }
    }

    // ============== Event Handlers ==============

    @FXML
    public void onSearch() {
        applyFilters();
    }

    @FXML
    public void onResetFilters() {
        if (searchField != null) {
            searchField.clear();
        }
        if (statusFilter != null) {
            statusFilter.getSelectionModel().selectFirst();
        }
        loadCourses();
    }

    @FXML
    public void onRefresh() {
        loadCourses();
        loadStatistics();
        showNotification("Data refreshed successfully");
    }

    private void applyFilters() {
        String searchTerm = searchField != null ? searchField.getText().trim() : "";
        String selectedStatus = statusFilter != null ? statusFilter.getValue() : "All Statuses";
        
        coursesList.clear();
        List<CourseManagementDTO> courses;
        
        if (!searchTerm.isEmpty()) {
            courses = courseGateway.searchCourses(searchTerm);
        } else if (selectedStatus != null && !"All Statuses".equals(selectedStatus)) {
            courses = courseGateway.getCoursesByStatus(selectedStatus);
        } else {
            courses = courseGateway.getAllCourses();
        }
        
        // Apply status filter if both search and status are set
        if (!searchTerm.isEmpty() && selectedStatus != null && !"All Statuses".equals(selectedStatus)) {
            courses = courses.stream()
                .filter(c -> selectedStatus.equalsIgnoreCase(c.getStatus()))
                .toList();
        }
        
        coursesList.addAll(courses);
        updatePageInfo();
    }

    private void onViewCourse(CourseManagementDTO course) {
        var toggle = new ButtonType("ARCHIVED".equalsIgnoreCase(course.getStatus()) ? "Restore" : "Archive",
                ButtonBar.ButtonData.LEFT);
        var delete = new ButtonType("Delete", ButtonBar.ButtonData.LEFT);
        var dialog = AppDialog.create(coursesTable, "Course details", 520, toggle, delete, ButtonType.CLOSE);
        var pane = dialog.getDialogPane();
        pane.lookupButton(delete).getStyleClass().add("course-delete");
        var details = new VBox(10);
        details.getStyleClass().add("course-card");
        Label name = new Label(course.getCourseTitle());
        name.setWrapText(true);
        name.setMinWidth(0);
        name.getStyleClass().add("course-name");
        details.getChildren().add(name);
        addDetail(details, "Course ID", String.valueOf(course.getId()));
        addDetail(details, "Owner", course.getUsername());
        addDetail(details, "Email", course.getUserEmail());
        addDetail(details, "Status", course.getStatus());
        addDetail(details, "Progress", course.getProgressDisplay() + " chapters (" + course.getFormattedCompletion() + ")");
        addDetail(details, "Questions", String.valueOf(course.getQuestionsCount()));
        addDetail(details, "Created", course.getFormattedDate());
        var scroll = new ScrollPane(details);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setPrefViewportHeight(Math.min(268, coursesTable.getScene().getHeight() - 180));
        pane.setContent(scroll);
        var result = dialog.showAndWait().orElse(ButtonType.CLOSE);
        if (result == toggle) onToggleArchive(course);
        if (result == delete) onDeleteCourse(course);
    }

    private static void addDetail(VBox details, String key, String value) {
        Label label = new Label(key);
        label.setMinWidth(100);
        label.getStyleClass().add("course-date");
        Label text = new Label(value == null || value.isBlank() ? "Unavailable" : value);
        text.setWrapText(true);
        text.setMinWidth(0);
        details.getChildren().add(new HBox(10, label, text));
    }

    private void onToggleArchive(CourseManagementDTO course) {
        String currentStatus = course.getStatus();
        String newStatus = "ARCHIVED".equalsIgnoreCase(currentStatus) ? "ACTIVE" : "ARCHIVED";
        String action = "ARCHIVED".equalsIgnoreCase(currentStatus) ? "restore" : "archive";
        
        String actionLabel = action.equals("archive") ? "Archive" : "Restore";
        if (AppDialog.confirm(coursesTable, actionLabel + " this course?", course.getCourseTitle(), actionLabel)) {
            boolean success = courseGateway.updateCourseStatus(course.getId(), newStatus);
            if (success) {
                showNotification("Course " + action + "d successfully");
                loadCourses();
                loadStatistics();
            } else {
                showError("Failed to " + action + " course");
            }
        }
    }

    private void onDeleteCourse(CourseManagementDTO course) {
        if (AppDialog.confirm(coursesTable, "Delete this course?",
                course.getCourseTitle() + "\nThis permanently deletes the course and all its chapters and questions.",
                "Delete course")) {
            boolean success = courseGateway.deleteCourse(course.getId());
            if (success) {
                showNotification("Course deleted successfully");
                loadCourses();
                loadStatistics();
            } else {
                showError("Failed to delete course");
            }
        }
    }

    private void showNotification(String message) {
        AppDialog.message(coursesTable, Alert.AlertType.INFORMATION, "Success", message).showAndWait();
    }

    private void showError(String message) {
        AppDialog.message(coursesTable, Alert.AlertType.ERROR, "Error", message).showAndWait();
    }
}
