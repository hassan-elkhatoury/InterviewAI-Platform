package com.interviewai.client.util;

import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

/** Keep the secondary panel readable, stacking it below the content on smaller windows. */
public final class ResponsiveColumns {
    private ResponsiveColumns() {}

    public static void configure(GridPane grid, Node secondary) {
        ColumnConstraints main = new ColumnConstraints();
        main.setMinWidth(0);
        main.setHgrow(Priority.ALWAYS);
        ColumnConstraints side = new ColumnConstraints(300, 300, 300);
        GridPane.setValignment(secondary, VPos.TOP);
        GridPane.setFillHeight(secondary, false);

        Runnable arrange = () -> {
            double width = grid.getWidth() - grid.getInsets().getLeft() - grid.getInsets().getRight();
            boolean alongside = secondary.isManaged() && width >= 860;
            int columns = alongside ? 2 : 1;
            if (grid.getColumnConstraints().size() == columns) return;
            if (alongside) {
                grid.getColumnConstraints().setAll(main, side);
            } else {
                grid.getColumnConstraints().setAll(main);
            }
            GridPane.setColumnIndex(secondary, alongside ? 1 : 0);
            GridPane.setRowIndex(secondary, alongside ? 0 : 1);
        };
        grid.widthProperty().addListener(observable -> arrange.run());
        secondary.managedProperty().addListener(observable -> arrange.run());
        arrange.run();
    }
}
