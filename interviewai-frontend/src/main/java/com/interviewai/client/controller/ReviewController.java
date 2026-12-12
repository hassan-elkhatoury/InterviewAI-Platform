package com.interviewai.client.controller;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

import com.interviewai.client.api.CourseProgressGateway;
import com.interviewai.client.api.QuestionGateway;
import com.interviewai.client.model.Chapter;
import com.interviewai.client.model.Question;
import com.interviewai.client.util.SessionContext;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Controller for the Review Incorrect Questions page
 * Displays all questions that were answered incorrectly for review
 */
public class ReviewController implements Initializable {

    // FXML Components - Header
    @FXML private Label reviewTitleLabel;
    @FXML private Label reviewSubtitleLabel;
    @FXML private Label incorrectCountLabel;

    // FXML Components - Filter Section
    @FXML private Button filterAllBtn;
    @FXML private Button filterChapterBtn;
    @FXML private Button retryAllBtn;

    // FXML Components - Content
    @FXML private VBox questionsContainer;
    @FXML private VBox emptyStateBox;

    // FXML Components - Bottom Bar
    @FXML private Button backToDashboardBtn;
    @FXML private Button startReviewBtn;
    @FXML private Label progressLabel;

    @FXML private Label emptyTitle;
    @FXML private Label emptyMessage;

    private record ReviewItem(Question question, String chapterName) {}
    private final List<ReviewItem> courseItems = new ArrayList<>();
    private final List<ReviewItem> chapterItems = new ArrayList<>();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        filterAllBtn.setOnAction(event -> display(false));
        filterChapterBtn.setOnAction(event -> display(true));
        retryAllBtn.setOnAction(event -> start(courseItems));
        backToDashboardBtn.setOnAction(event -> onBackToDashboard());

        Integer courseId = SessionContext.getActiveCourseId();
        if (courseId == null || courseId <= 0) {
            showUnavailable("Select a course", "Choose a course on the dashboard first.");
            return;
        }
        try {
            var course = new CourseProgressGateway().getCourseById(courseId);
            setChapters(course.getChapters(), SessionContext.getActiveChapterId());
        } catch (Exception e) {
            e.printStackTrace();
            showUnavailable("Couldn’t load questions", "Reopen Review to try again.");
        }
    }

    void setChapters(List<Chapter> chapters, Integer currentChapterId) {
        courseItems.clear();
        chapterItems.clear();
        boolean hasChapter = false;
        for (Chapter chapter : chapters) {
            boolean current = currentChapterId != null && chapter.getId() == currentChapterId;
            hasChapter |= current;
            for (Question question : chapter.getQuestions()) {
                if (!QuestionGateway.needsReview(question)) continue;
                ReviewItem item = new ReviewItem(question, chapter.getName());
                courseItems.add(item);
                if (current) chapterItems.add(item);
            }
        }
        filterAllBtn.setText("All (" + courseItems.size() + ")");
        filterChapterBtn.setText("Current Chapter (" + chapterItems.size() + ")");
        filterChapterBtn.setDisable(!hasChapter);
        retryAllBtn.setDisable(courseItems.isEmpty());
        display(false);
    }

    private void display(boolean currentOnly) {
        List<ReviewItem> items = currentOnly ? chapterItems : courseItems;
        filterAllBtn.getStyleClass().remove("filter-btn-active");
        filterChapterBtn.getStyleClass().remove("filter-btn-active");
        (currentOnly ? filterChapterBtn : filterAllBtn).getStyleClass().add("filter-btn-active");
        incorrectCountLabel.setText(String.valueOf(items.size()));
        progressLabel.setText(items.size() == 1 ? "1 question" : items.size() + " questions");
        startReviewBtn.setDisable(items.isEmpty());
        startReviewBtn.setOnAction(event -> start(items));
        emptyStateBox.setVisible(items.isEmpty());
        emptyStateBox.setManaged(items.isEmpty());
        questionsContainer.getChildren().clear();
        for (int i = 0; i < items.size(); i++) {
            ReviewItem item = items.get(i);
            createQuestionCard(item.question(), i + 1, item.chapterName());
        }
    }

    private void showUnavailable(String title, String message) {
        setChapters(List.of(), null);
        emptyTitle.setText(title);
        emptyMessage.setText(message);
    }

    private void start(List<ReviewItem> items) {
        MainLayoutController.getInstance().startReview(items.stream().map(ReviewItem::question).toList());
    }

    /**
     * Create a question card UI element
     */
    private void createQuestionCard(Question question, int displayNumber, String chapterName) {
        VBox questionCard = new VBox();
        questionCard.getStyleClass().add("review-question-card");
        
        // Question Header
        HBox questionHeader = new HBox();
        questionHeader.setAlignment(Pos.CENTER_LEFT);
        questionHeader.setSpacing(12);
        questionHeader.getStyleClass().add("review-question-header");
        
        // Question number badge
        Label questionNumber = new Label();
        questionNumber.setText("Q" + displayNumber);
        questionNumber.getStyleClass().add("question-number-badge");
        
        // Chapter tag
        Label chapterTag = new Label();
        chapterTag.setText(chapterName);
        chapterTag.getStyleClass().add("chapter-tag");

        // Spacer
        Region divider = new Region();
        HBox.setHgrow(divider, Priority.ALWAYS);

        // Status badge
        Label questionStatus = new Label();
        questionStatus.setText("Incorrect");
        questionStatus.getStyleClass().add("status-badge-incorrect");

        // Assemble header
        questionHeader.getChildren().addAll(questionNumber, chapterTag, divider, questionStatus);

        // Question text
        Label questionText = new Label();
        questionText.setText(question.getQuestion());
        questionText.getStyleClass().add("review-question-text");
        questionText.setWrapText(true);

        // Assemble card
        questionCard.getChildren().addAll(questionHeader, questionText);
        
        // Add to container
        questionsContainer.getChildren().add(questionCard);
    }

    /**
     * Navigate back to dashboard
     */
    private void onBackToDashboard() {
        System.out.println("Back to dashboard");
        
        MainLayoutController mainLayout = MainLayoutController.getInstance();
        if (mainLayout != null) {
            mainLayout.loadContent("/fxml/DashboardContent.fxml", "dashboard");
        }
    }
}
