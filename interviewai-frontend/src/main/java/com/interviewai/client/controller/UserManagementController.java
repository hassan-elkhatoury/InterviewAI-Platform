package com.interviewai.client.controller;

import com.interviewai.client.util.AppDialog;
import java.io.File;
import java.io.IOException;
import com.interviewai.client.api.ApiException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import com.interviewai.client.api.UserGateway;
import com.interviewai.client.api.UserManagementGateway;
import com.interviewai.client.api.RoleGateway;
import com.interviewai.client.api.ProgressGateway;
import com.interviewai.client.model.User;
import com.interviewai.client.model.UserManagementDTO;
import com.interviewai.client.model.Role;
import com.interviewai.client.model.OnboardingData;
import com.interviewai.client.util.Routes;
import com.interviewai.client.util.SceneNavigator;
import com.interviewai.client.util.SessionContext;

import javafx.application.Platform;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.geometry.Pos;
import java.awt.Desktop;

/**
 * Controller for User Management in Admin Panel.
 * Handles user directory, search, filtering, and admin actions.
 */
public class UserManagementController {

    // =============== FXML UI Components ===============
    
    // Search & Filter Controls
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterInterviewType;
    @FXML private ComboBox<String> filterLanguage;
    @FXML private ComboBox<String> filterStatus;
    @FXML private ComboBox<String> filterProgress;
    @FXML private Button clearFiltersBtn;
    
    // User Directory Table
    @FXML private TableView<UserManagementDTO> userTable;
    @FXML private TableColumn<UserManagementDTO, Integer> colId;
    @FXML private TableColumn<UserManagementDTO, String> colUsername;
    @FXML private TableColumn<UserManagementDTO, String> colEmail;
    @FXML private TableColumn<UserManagementDTO, String> colRole;
    @FXML private TableColumn<UserManagementDTO, String> colStatus;
    @FXML private TableColumn<UserManagementDTO, String> colInterviewType;
    @FXML private TableColumn<UserManagementDTO, String> colLanguage;
    @FXML private TableColumn<UserManagementDTO, Integer> colXP;
    @FXML private TableColumn<UserManagementDTO, String> colLastActive;
    @FXML private TableColumn<UserManagementDTO, Void> colActions;
    @FXML private Label resultCount;
    
    // Directory counts
    @FXML private Label totalUsersLabel;
    @FXML private Label activeTodayLabel;
    
    // User Profile Panel
    @FXML private VBox profilePanel;
    @FXML private ScrollPane profileScroll;
    @FXML private Label avatarInitials;
    @FXML private Label profileName;
    @FXML private Label profileEmail;
    @FXML private Label profileStatus;
    @FXML private Label profileRole;
    
    // Quick Stats
    @FXML private Label statXP;
    @FXML private Label statStreak;
    @FXML private Label statBadges;
    @FXML private Label statLessons;
    
    // Info Labels
    @FXML private Label infoInterviewType;
    @FXML private Label infoLanguage;
    @FXML private Label infoTimeline;
    @FXML private Label infoContext;
    @FXML private Label infoUserId;
    @FXML private Label infoJoined;
    @FXML private Label infoLastActive;
    @FXML private Label info2FA;
    
    // Progress Labels
    @FXML private Label progressLessons;
    @FXML private Label progressQuizScore;
    @FXML private Label progressSimScore;
    @FXML private Label progressCourses;
    
    // Badges
    @FXML private FlowPane badgesPane;
    
    // Action Buttons
    @FXML private Button suspendBtn;
    @FXML private Button activateBtn;
    @FXML private Button resetXPBtn;
    @FXML private Button resetProgressBtn;
    @FXML private Button editProfileBtn;
    
    // Sidebar
    @FXML private AdminSidebarController adminSidebarController;
    
    // =============== Data & Services ===============
    private UserManagementGateway userManagementGateway;
    private UserGateway userGateway;
    private RoleGateway roleGateway;
    private User currentAdmin;
    private UserManagementDTO selectedUser;
    
    private ObservableList<UserManagementDTO> allUsers = FXCollections.observableArrayList();
    private FilteredList<UserManagementDTO> filteredUsers;
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MMM d, yyyy");
    
    public UserManagementController() {
        this.userManagementGateway = new UserManagementGateway();
        this.userGateway = new UserGateway();
        this.roleGateway = new RoleGateway();
        this.currentAdmin = SessionContext.getCurrentUser();
    }
    
    @FXML
    public void initialize() {
        // Set sidebar active page
        if (adminSidebarController != null) {
            adminSidebarController.setActivePage("users");
        }
        
        // Setup filters
        setupFilters();
        
        // Setup table columns
        setupTableColumns();
        
        // Load users
        loadUsers();
        
        // Setup search functionality
        setupSearch();
        
        // Setup button handlers
        setupButtonHandlers();
    }

    private void openProfile(UserManagementDTO user) {
        var dialog = AppDialog.create(userTable, "User profile", 540, ButtonType.CLOSE);
        profilePanel.setPrefHeight(Math.min(560, Math.max(240, userTable.getScene().getHeight() - 180)));
        profileScroll.setVvalue(0);
        showUserProfile(user);
        dialog.getDialogPane().setContent(profilePanel);
        try {
            dialog.showAndWait();
        } finally {
            dialog.getDialogPane().setContent(null);
            selectedUser = null;
            enableActionButtons(false);
            applyFilters();
        }
    }

    private void setupFilters() {
        if (filterInterviewType != null) {
            filterInterviewType.setItems(FXCollections.observableArrayList(
                "All Types", "JOB", "VISA", "INTERNSHIP", "UNIVERSITY"
            ));
            filterInterviewType.setValue("All Types");
            filterInterviewType.setOnAction(e -> applyFilters());
        }
        
        if (filterLanguage != null) {
            filterLanguage.setItems(FXCollections.observableArrayList(
                "All Languages", "ENGLISH", "FRENCH", "ARABIC", "SPANISH"
            ));
            filterLanguage.setValue("All Languages");
            filterLanguage.setOnAction(e -> applyFilters());
        }
        
        if (filterStatus != null) {
            filterStatus.setItems(FXCollections.observableArrayList(
                "All Status", "Active", "Suspended"
            ));
            filterStatus.setValue("All Status");
            filterStatus.setOnAction(e -> applyFilters());
        }
        
        if (filterProgress != null) {
            filterProgress.setItems(FXCollections.observableArrayList(
                "All Levels", "Beginner (0-100 XP)", "Intermediate (100-500 XP)", "Advanced (500+ XP)"
            ));
            filterProgress.setValue("All Levels");
            filterProgress.setOnAction(e -> applyFilters());
        }
    }
    
    private void setupTableColumns() {
        userTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        colActions.setCellFactory(column -> new ViewButtonCell<>("View user", this::openProfile));

        // Reserve room for the action column and scrollbar before adding optional fields.
        var available = userTable.widthProperty().subtract(colActions.getMinWidth() + 20);
        colId.visibleProperty().bind(available.greaterThanOrEqualTo(790));
        colLanguage.visibleProperty().bind(available.greaterThanOrEqualTo(714));
        colInterviewType.visibleProperty().bind(available.greaterThanOrEqualTo(650));
        colLastActive.visibleProperty().bind(available.greaterThanOrEqualTo(558));
        colXP.visibleProperty().bind(available.greaterThanOrEqualTo(470));
        colEmail.visibleProperty().bind(available.greaterThanOrEqualTo(422));
        colRole.visibleProperty().bind(available.greaterThanOrEqualTo(278));
        if (colId != null) {
            colId.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getId()).asObject());
        }
        if (colUsername != null) {
            colUsername.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getUsername()));
        }
        if (colEmail != null) {
            colEmail.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getEmail()));
        }
        if (colRole != null) {
            colRole.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getRole()));
            colRole.setCellFactory(col -> new TableCell<UserManagementDTO, String>() {
                @Override
                protected void updateItem(String role, boolean empty) {
                    super.updateItem(role, empty);
                    if (empty || role == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        Label badge = new Label(displayRole(role));
                        badge.getStyleClass().add(role.endsWith("ADMIN")
                            ? "role-admin-cell" : "role-user-cell");
                        setGraphic(badge);
                        setText(null);
                    }
                }
            });
        }
        if (colStatus != null) {
            colStatus.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getStatusString()));
            colStatus.setCellFactory(col -> new TableCell<UserManagementDTO, String>() {
                @Override
                protected void updateItem(String status, boolean empty) {
                    super.updateItem(status, empty);
                    if (empty || status == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        Label badge = new Label(status);
                        badge.getStyleClass().add("Active".equals(status) ? "status-active" : "status-suspended");
                        setGraphic(badge);
                        setText(null);
                    }
                }
            });
        }
        if (colInterviewType != null) {
            colInterviewType.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getInterviewType() != null ? data.getValue().getInterviewType() : "N/A"));
        }
        if (colLanguage != null) {
            colLanguage.setCellValueFactory(data -> new SimpleStringProperty(
                data.getValue().getLanguage() != null ? data.getValue().getLanguage() : "N/A"));
        }
        if (colXP != null) {
            colXP.setCellValueFactory(data -> new SimpleIntegerProperty(data.getValue().getTotalXP()).asObject());
        }
        if (colLastActive != null) {
            colLastActive.setCellValueFactory(data -> {
                LocalDateTime lastActive = data.getValue().getLastActive();
                if (lastActive != null) {
                    return new SimpleStringProperty(lastActive.format(DATE_FORMATTER));
                }
                return new SimpleStringProperty("N/A");
            });
        }
        
    }

    private static String displayRole(String role) {
        if (role == null || role.isBlank()) return "—";
        String name = role.replaceFirst("^ROLE_", "").replace('_', ' ');
        return name.isEmpty() ? role : name.substring(0, 1) + name.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private void setupSearch() {
        if (searchField != null) {
            searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        }
    }
    
    private void setupButtonHandlers() {
        if (clearFiltersBtn != null) clearFiltersBtn.setOnAction(this::onClearFilters);
        if (suspendBtn != null) suspendBtn.setOnAction(this::onSuspendUser);
        if (activateBtn != null) activateBtn.setOnAction(this::onActivateUser);
        if (resetXPBtn != null) resetXPBtn.setOnAction(this::onResetXP);
        if (resetProgressBtn != null) resetProgressBtn.setOnAction(this::onResetProgress);
        if (editProfileBtn != null) editProfileBtn.setOnAction(this::onEditProfile);
    }
    
    private void loadUsers() {
        new Thread(() -> {
            try {
                List<UserManagementDTO> users = userManagementGateway.getAllUsersWithDetails();
                
                Platform.runLater(() -> {
                    allUsers.clear();
                    allUsers.addAll(users);
                    
                    filteredUsers = new FilteredList<>(allUsers, p -> true);
                    SortedList<UserManagementDTO> sortedUsers = new SortedList<>(filteredUsers);
                    sortedUsers.comparatorProperty().bind(userTable.comparatorProperty());
                    userTable.setItems(sortedUsers);
                    totalUsersLabel.setText(String.valueOf(users.size()));
                    LocalDate today = LocalDate.now(ZoneOffset.UTC);
                    long activeToday = users.stream()
                            .map(UserManagementDTO::getLastActive)
                            .filter(time -> time != null && time.toLocalDate().equals(today))
                            .count();
                    activeTodayLabel.setText(String.valueOf(activeToday));
                    applyFilters();
                });
            } catch (ApiException e) {
                e.printStackTrace();
                Platform.runLater(() -> showError("Failed to load users: " + e.getMessage()));
            }
        }).start();
    }
    
    private void applyFilters() {
        if (filteredUsers == null) return;
        
        String searchText = searchField != null ? searchField.getText().toLowerCase() : "";
        String interviewType = filterInterviewType != null ? filterInterviewType.getValue() : "All Types";
        String language = filterLanguage != null ? filterLanguage.getValue() : "All Languages";
        String status = filterStatus != null ? filterStatus.getValue() : "All Status";
        String progress = filterProgress != null ? filterProgress.getValue() : "All Levels";
        
        filteredUsers.setPredicate(user -> {
            // Search filter
            if (!searchText.isEmpty()) {
                boolean matchesSearch = user.getUsername().toLowerCase().contains(searchText) ||
                                       (user.getEmail() != null && user.getEmail().toLowerCase().contains(searchText));
                if (!matchesSearch) return false;
            }
            
            // Interview type filter
            if (!"All Types".equals(interviewType)) {
                if (user.getInterviewType() == null || !interviewType.equals(user.getInterviewType())) return false;
            }
            
            // Language filter
            if (!"All Languages".equals(language)) {
                if (user.getLanguage() == null || !language.equals(user.getLanguage())) return false;
            }
            
            // Status filter
            if (!"All Status".equals(status)) {
                String userStatus = user.isActive() ? "Active" : "Suspended";
                if (!status.equals(userStatus)) return false;
            }
            
            // Progress level filter
            if (!"All Levels".equals(progress)) {
                int xp = user.getTotalXP();
                switch (progress) {
                    case "Beginner (0-100 XP)":
                        if (xp > 100) return false;
                        break;
                    case "Intermediate (100-500 XP)":
                        if (xp <= 100 || xp > 500) return false;
                        break;
                    case "Advanced (500+ XP)":
                        if (xp <= 500) return false;
                        break;
                }
            }
            
            return true;
        });
        
        resultCount.setText(filteredUsers.size() + " of " + allUsers.size());
    }

    @FXML
    public void onClearFilters(ActionEvent event) {
        if (searchField != null) searchField.clear();
        if (filterInterviewType != null) filterInterviewType.setValue("All Types");
        if (filterLanguage != null) filterLanguage.setValue("All Languages");
        if (filterStatus != null) filterStatus.setValue("All Status");
        if (filterProgress != null) filterProgress.setValue("All Levels");
        applyFilters();
    }
    
    private void showUserProfile(UserManagementDTO user) {
        selectedUser = user;
        
        // Enable action buttons
        enableActionButtons(true);
        
        // Update avatar and basic info
        if (avatarInitials != null) avatarInitials.setText(user.getInitials());
        if (profileName != null) profileName.setText(user.getUsername());
        if (profileEmail != null) profileEmail.setText(user.getEmail());
        
        // Update status badge - make visible
        if (profileStatus != null) {
            profileStatus.setText(user.getStatusString());
            profileStatus.setVisible(true);
            profileStatus.setManaged(true);
            profileStatus.getStyleClass().removeAll("suspended");
            if (!user.isActive()) {
                profileStatus.getStyleClass().add("suspended");
            }
        }
        
        // Update role badge - make visible
        if (profileRole != null) {
            profileRole.setText(displayRole(user.getRole()));
            profileRole.setVisible(true);
            profileRole.setManaged(true);
            profileRole.getStyleClass().removeAll("admin");
            if ("ADMIN".equalsIgnoreCase(user.getRole()) || "SUPER_ADMIN".equalsIgnoreCase(user.getRole())) {
                profileRole.getStyleClass().add("admin");
            }
        }
        
        // Update quick stats
        if (statXP != null) statXP.setText(String.valueOf(user.getTotalXP()));
        if (statStreak != null) statStreak.setText(String.valueOf(user.getCurrentStreak()));
        if (statBadges != null) statBadges.setText(String.valueOf(user.getBadgeCount()));
        if (statLessons != null) statLessons.setText(String.valueOf(user.getCompletedLessons()));
        
        // Update interview details
        if (infoInterviewType != null) infoInterviewType.setText(user.getInterviewType() != null ? user.getInterviewType() : "-");
        if (infoLanguage != null) infoLanguage.setText(user.getLanguage() != null ? user.getLanguage() : "-");
        if (infoTimeline != null) infoTimeline.setText(user.getTimeline() != null ? user.getTimeline() : "-");
        if (infoContext != null) infoContext.setText(user.getContext() != null ? user.getContext() : "-");
        
        // Update account details
        if (infoUserId != null) infoUserId.setText(String.valueOf(user.getId()));
        infoJoined.setText(user.getCreatedAt() == null ? "—" : user.getCreatedAt().format(DATE_FORMATTER));
        infoLastActive.setText(user.getLastActive() == null ? "—" : user.getLastActive().format(DATE_FORMATTER));
        if (info2FA != null) info2FA.setText(user.isTwoFactorEnabled() ? "Enabled" : "Disabled");
        
        // Update progress details
        if (progressLessons != null) progressLessons.setText(String.valueOf(user.getCompletedLessons()));
        if (progressQuizScore != null) progressQuizScore.setText(String.format("%.0f%%", user.getQuizAvgScore()));
        if (progressSimScore != null) progressSimScore.setText(String.valueOf(user.getSimulationScore()));
        if (progressCourses != null) progressCourses.setText(String.valueOf(user.getEnrolledCourses()));
        
        // Update suspend/activate buttons
        updateSuspendActivateButtons(user.isActive());
        
        badgesPane.getChildren().clear();
        loadUserBadges(user.getId());
    }
    
    private void enableActionButtons(boolean enabled) {
        if (suspendBtn != null) suspendBtn.setDisable(!enabled);
        if (activateBtn != null) activateBtn.setDisable(!enabled);
        if (resetXPBtn != null) resetXPBtn.setDisable(!enabled);
        if (resetProgressBtn != null) resetProgressBtn.setDisable(!enabled);
        if (editProfileBtn != null) editProfileBtn.setDisable(!enabled);
    }
    
    private void updateSuspendActivateButtons(boolean isActive) {
        if (suspendBtn != null) {
            suspendBtn.setVisible(isActive);
            suspendBtn.setManaged(isActive);
        }
        if (activateBtn != null) {
            activateBtn.setVisible(!isActive);
            activateBtn.setManaged(!isActive);
        }
    }
    
    private void loadUserBadges(int userId) {
        if (badgesPane == null) return;
        
        new Thread(() -> {
            try {
                List<String> badges = userManagementGateway.getUserBadges(userId);
                Platform.runLater(() -> {
                    if (selectedUser == null || selectedUser.getId() != userId) return;
                    badgesPane.getChildren().clear();
                    if (badges.isEmpty()) {
                        badgesPane.getChildren().add(new Label("No badges yet"));
                    } else {
                        for (String badge : badges) {
                            Label badgeLabel = new Label("🏆 " + badge);
                            badgeLabel.getStyleClass().add("badge-item");
                            badgesPane.getChildren().add(badgeLabel);
                        }
                    }
                });
            } catch (ApiException e) {
                e.printStackTrace();
            }
        }).start();
    }
    
    @FXML
    public void onSuspendUser(ActionEvent event) {
        if (selectedUser == null) return;
        
        if (AppDialog.confirm(profilePanel, "Suspend user?",
                "Suspend access for " + selectedUser.getUsername() + "?", "Suspend")) {
            try {
                userManagementGateway.suspendUser(selectedUser.getId());
                selectedUser.setActive(false);
                userTable.refresh();
                showUserProfile(selectedUser);
                showSuccess("User suspended successfully!");
            } catch (ApiException e) {
                showError("Failed to suspend user: " + e.getMessage());
            }
        }
    }
    
    @FXML
    public void onActivateUser(ActionEvent event) {
        if (selectedUser == null) return;
        
        if (AppDialog.confirm(profilePanel, "Activate user?",
                "Activate access for " + selectedUser.getUsername() + "?", "Activate")) {
            try {
                userManagementGateway.activateUser(selectedUser.getId());
                selectedUser.setActive(true);
                userTable.refresh();
                showUserProfile(selectedUser);
                showSuccess("User activated successfully!");
            } catch (ApiException e) {
                showError("Failed to activate user: " + e.getMessage());
            }
        }
    }
    
    @FXML
    public void onResetXP(ActionEvent event) {
        if (selectedUser == null) return;
        
        if (AppDialog.confirm(profilePanel, "Reset XP?",
                "Permanently reset all XP to zero for " + selectedUser.getUsername() + "?", "Reset XP")) {
            try {
                userManagementGateway.resetUserXP(selectedUser.getId());
                selectedUser.setTotalXP(0);
                userTable.refresh();
                showUserProfile(selectedUser);
                showSuccess("XP reset successfully!");
            } catch (ApiException e) {
                showError("Failed to reset XP: " + e.getMessage());
            }
        }
    }
    
    @FXML
    public void onResetProgress(ActionEvent event) {
        if (selectedUser == null) return;
        
        if (AppDialog.confirm(profilePanel, "Reset all progress?",
                "Permanently reset XP, course progress and chapter completions for " + selectedUser.getUsername() + "?", "Reset progress")) {
            try {
                userManagementGateway.resetUserProgress(selectedUser.getId());
                selectedUser.setTotalXP(0);
                selectedUser.setCompletedLessons(0);
                userTable.refresh();
                showUserProfile(selectedUser);
                showSuccess("Progress reset successfully!");
            } catch (ApiException e) {
                showError("Failed to reset progress: " + e.getMessage());
            }
        }
    }
    
    @FXML
    public void onEditProfile(ActionEvent event) {
        if (selectedUser == null) return;
        
        Dialog<ButtonType> dialog = AppDialog.create(profilePanel, "Edit " + selectedUser.getUsername(),
                460, ButtonType.CANCEL, ButtonType.APPLY);
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.APPLY)).setText("Save changes");
        
        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        
        TextField emailField = new TextField(selectedUser.getEmail());
        ComboBox<String> roleCombo = new ComboBox<>();
        try {
            List<Role> roles = roleGateway.getAllRoles();
            for (Role role : roles) {
                roleCombo.getItems().add(role.getName());
            }
        } catch (ApiException e) {
            roleCombo.getItems().addAll("ROLE_USER", "ROLE_ADMIN");
        }
        roleCombo.setValue(selectedUser.getRole());
        
        grid.add(new Label("Email:"), 0, 0);
        grid.add(emailField, 1, 0);
        GridPane.setHgrow(emailField, javafx.scene.layout.Priority.ALWAYS);
        roleCombo.setMaxWidth(Double.MAX_VALUE);
        grid.add(new Label("Role:"), 0, 1);
        grid.add(roleCombo, 1, 1);
        
        dialog.getDialogPane().setContent(grid);
        
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.APPLY) {
            try {
                // Update email
                if (!emailField.getText().equals(selectedUser.getEmail())) {
                    userManagementGateway.updateUserEmail(selectedUser.getId(), emailField.getText());
                    selectedUser.setEmail(emailField.getText());
                }
                
                // Update role if changed
                if (!selectedUser.getRole().equals(roleCombo.getValue())) {
                    userManagementGateway.updateUserRole(selectedUser.getId(), roleCombo.getValue());
                    selectedUser.setRole(roleCombo.getValue());
                }
                
                userTable.refresh();
                showUserProfile(selectedUser);
                showSuccess("User updated successfully!");
            } catch (ApiException e) {
                showError("Failed to update user: " + e.getMessage());
            }
        }
    }
    
    private void navigateTo(String route) {
        try {
            Stage stage = (Stage) userTable.getScene().getWindow();
            SceneNavigator.switchTo(stage, route, stage.getWidth(), stage.getHeight());
        } catch (IOException e) {
            showError("Navigation failed: " + e.getMessage());
        }
    }
    
    // =============== Helpers ===============
    
    private void showSuccess(String message) {
        AppDialog.message(profilePanel, Alert.AlertType.INFORMATION, "Success", message).showAndWait();
    }
    
    private void showError(String message) {
        AppDialog.message(selectedUser == null ? userTable : profilePanel, Alert.AlertType.ERROR, "Error", message).showAndWait();
    }
}
