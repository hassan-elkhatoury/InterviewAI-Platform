package com.interviewai.client.controller;

import java.util.function.Consumer;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;

final class ViewButtonCell<T> extends TableCell<T, Void> {
    private final Button view;

    ViewButtonCell(String text, Consumer<T> open) {
        view = new Button(text);
        view.getStyleClass().add("table-view-btn");
        view.setOnAction(event -> {
            // TableView reuses cells when sorting, filtering and scrolling.
            T item = getTableRow().getItem();
            if (item != null) open.accept(item);
        });
    }

    @Override
    protected void updateItem(Void item, boolean empty) {
        super.updateItem(item, empty);
        setGraphic(empty ? null : view);
    }
}
