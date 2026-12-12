package com.interviewai.client.api;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.*;
import java.util.List;
import com.interviewai.client.model.Chapter;
import com.interviewai.client.model.Question;
import com.interviewai.client.controller.ReviewController;
import com.interviewai.client.controller.ChoiceFeedback;
import javafx.scene.layout.VBox;
import javafx.scene.control.RadioButton;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import com.interviewai.client.controller.MainLayoutController;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.stage.Window;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import org.junit.jupiter.api.*;

class FxmlLoadTest {
  @BeforeAll
  static void toolkit() throws Exception {
    CountDownLatch ready = new CountDownLatch(1);
    Platform.startup(
        () -> {
          Platform.setImplicitExit(false);
          ready.countDown();
        });
    assertTrue(ready.await(20, TimeUnit.SECONDS));
  }

  @AfterAll
  static void stopToolkit() {
    Platform.exit();
  }

  @Test
  void signInAndRegistrationViewsLoadAfterPackageIsolation() throws Exception {
    FutureTask<Void> task =
        new FutureTask<>(
            () -> {
              for (String view :
                  new String[] {
                    "LoginView.fxml", "CreateAccountView.fxml", "OnboardingView.fxml"
                  }) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/" + view));
                Parent root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
              }
              return null;
            });
    Platform.runLater(task);
    task.get(20, TimeUnit.SECONDS);
  }

  @Test
  void emptyCredentialsOpenThemedWarnings() throws Exception {
    FutureTask<Void> task = new FutureTask<>(() -> {
      for (String view : new String[] {"LoginView", "CreateAccountView"}) {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/" + view + ".fxml"));
        new Scene(root);
        Button submit = (Button) root.lookup(view.equals("LoginView") ? "#loginButton" : "#createAccountButton");
        FutureTask<Void> check = new FutureTask<>(() -> {
          Window window = Window.getWindows().stream().filter(Window::isShowing).findFirst().orElseThrow();
          try {
            DialogPane pane = assertInstanceOf(DialogPane.class, window.getScene().getRoot());
            assertTrue(pane.getStyleClass().contains("app-dialog"));
            assertNotNull(pane.lookup(".dialog-icon.warning"));
            assertTrue(pane.lookupButton(ButtonType.OK).isVisible());
            assertTrue(pane.lookup(".dialog-message").getBoundsInParent().getHeight() > 0);
          } finally {
            window.hide();
          }
          return null;
        });
        Platform.runLater(check);
        submit.fire();
        check.get(2, TimeUnit.SECONDS);
      }
      return null;
    });
    Platform.runLater(task);
    task.get(30, TimeUnit.SECONDS);
  }

  @Test
  void dashboardAndLessonReflowWithoutPushingNextOutsideTheWindow() throws Exception {
    FutureTask<Void> task = new FutureTask<>(() -> {
      FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainLayout.fxml"));
      Region root = loader.load();
      new Scene(root, 1280, 680);
      MainLayoutController main = loader.getController();
      layout(root, 1280);
      GridPane dashboard = (GridPane) root.lookup("#dashboardColumns");
      assertNotNull(dashboard);
      for (int width : new int[] {1280, 900}) {
        layout(root, width);
        assertEquals(width == 1280 ? 2 : 1, dashboard.getColumnConstraints().size());
        assertNotNull(root.lookup("#badgeLabel"));
      }

      main.loadContent("/fxml/LessonView.fxml", "lesson");
      layout(root, 900);
      Region feedback = (Region) root.lookup("#aiValidationPanel");
      feedback.setManaged(true);
      feedback.setVisible(true);
      Label question = (Label) root.lookup("#questionTextLabel");
      question.setText("Explain the difference between these two implementations. ".repeat(10));
      Button next = (Button) root.lookup("#nextButton");
      next.setVisible(true);
      next.setManaged(true);
      GridPane lesson = (GridPane) root.lookup("#lessonColumns");
      for (int width : new int[] {900, 1280, 900}) {
        layout(root, width);
        assertEquals(width == 1280 ? 2 : 1, lesson.getColumnConstraints().size());
        assertTrue(feedback.getWidth() >= 290, "Feedback must have a readable line length");
        var bounds = next.localToScene(next.getLayoutBounds());
        assertTrue(bounds.getMinY() >= 0 && bounds.getMaxY() <= root.getHeight());
        assertTrue(bounds.getMinX() >= 0 && bounds.getMaxX() <= width);
        assertTrue(bounds.getHeight() >= 32);
      }
      return null;
    });
    Platform.runLater(task);
    task.get(20, TimeUnit.SECONDS);
  }

  @Test
  void reviewButtonsOpenTheSelectedQuestions() throws Exception {
    FutureTask<Void> task = new FutureTask<>(() -> {
      FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainLayout.fxml"));
      Region root = loader.load();
      new Scene(root, 900, 540);
      MainLayoutController main = loader.getController();
      var missed = new Question(1, "Java records?", Question.QuestionType.MULTIPLE_CHOICE,
          List.of("To act as mutable structures", "To carry data", "To carry data automatically", "To replace tables"), null, null, Question.QuestionStatus.INCORRECT);
      var other = new Question(2, "Explain streams", Question.QuestionType.SHORT_ANSWER,
          List.of(), null, null, Question.QuestionStatus.INCORRECT);
      var chapters = List.of(
          new Chapter(1, 1, "Streams", "", List.of(other), Chapter.ChapterStatus.IN_PROGRESS),
          new Chapter(2, 2, "Records", "", List.of(missed), Chapter.ChapterStatus.IN_PROGRESS));
      var populate = ReviewController.class.getDeclaredMethod("setChapters", List.class, Integer.class);
      populate.setAccessible(true);
      for (boolean retryAll : new boolean[] {false, true}) {
        main.loadContent("/fxml/ReviewView.fxml", "review");
        layout(root, 900);
        assertTrue(root.lookup("#startReviewBtn").isDisabled());
        populate.invoke(main.getCurrentContentController(), chapters, 2);
        ((Button) root.lookup("#filterChapterBtn")).fire();
        assertEquals("1", ((Label) root.lookup("#incorrectCountLabel")).getText());
        ((Button) root.lookup(retryAll ? "#retryAllBtn" : "#startReviewBtn")).fire();
        layout(root, 900);
        assertEquals(retryAll ? "Explain streams" : "Java records?",
            ((Label) root.lookup("#questionTextLabel")).getText());
        assertEquals(retryAll ? "Question 1 of 2" : "Question 1 of 1",
            ((Label) root.lookup("#questionProgressLabel")).getText());
        assertEquals(!retryAll, root.lookup("#finishButton").isVisible());
        assertEquals(retryAll, root.lookup("#shortAnswerBox").isVisible());
        if (!retryAll) {
          VBox choices = (VBox) root.lookup("#choicesContainer");
          assertEquals(4, choices.getChildren().size());
          ((RadioButton) choices.getChildren().get(0).lookup(".radio-button")).fire();
          ChoiceFeedback.show(choices, "  TO CARRY DATA ");
          assertEquals(1, choices.lookupAll(".choice-box-correct").size());
          assertEquals(1, choices.lookupAll(".choice-box-incorrect").size());
          assertSame(choices.getChildren().get(1), choices.lookup(".choice-box-correct"));
          assertSame(choices.getChildren().get(0), choices.lookup(".choice-box-incorrect"));
        }
      }
      return null;
    });
    Platform.runLater(task);
    task.get(30, TimeUnit.SECONDS);
  }

  private static void layout(Region root, int width) {
    root.resize(width, 540);
    root.applyCss();
    root.layout();
    root.layout();
  }
}
