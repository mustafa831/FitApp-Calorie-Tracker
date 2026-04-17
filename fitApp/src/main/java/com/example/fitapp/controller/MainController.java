package com.example.fitapp.controller;

import animatefx.animation.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

// MUST implement Serializable to be saved to a file
record Food(String name, int calories, int p, int c, int f) implements Serializable {
    public Food(String name, int calories) {
        this(name, calories, 0, 0, 0);
    }
}

public class MainController {

    @FXML private TextField foodNameField, caloriesField, proteinField, carbsField, fatField;
    @FXML private ListView<Food> foodListView;
    @FXML private Label totalCaloriesLabel;
    @FXML private PieChart caloriePieChart;

    @FXML private ListView<Food> suggestionsListView;
    @FXML private TextField targetField, weightField, heightField;
    @FXML private Label bmiResultLabel;
    @FXML private VBox mainContainer;

    private int dailyTarget = 2000;
    private ObservableList<Food> foodData = FXCollections.observableArrayList();
    private ObservableList<Food> suggestionData = FXCollections.observableArrayList();
    private final String SAVE_FILE = "fitapp_data.dat";

    @FXML
    public void initialize() {
        new FadeIn(mainContainer).play();

        // Setup Lists
        foodListView.setItems(foodData);
        suggestionsListView.setItems(suggestionData);

        foodListView.setCellFactory(param -> createFoodCell(true));
        suggestionsListView.setCellFactory(param -> createFoodCell(false));

        loadAllSuggestions();

        suggestionsListView.setOnMouseClicked(event -> {
            Food selected = suggestionsListView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                addFoodItem(selected);
                new Pulse(caloriePieChart).play();
            }
        });

        // LOAD DATA ON STARTUP
        loadSystem();
        targetField.setText(String.valueOf(dailyTarget));
        updateStats();
    }

    @FXML
    protected void onAddFood() {
        String name = foodNameField.getText();
        String calText = caloriesField.getText();

        if (name.isEmpty() || calText.isEmpty() || !calText.matches("\\d+")) {
            new Shake(foodNameField).play();
            new Shake(caloriesField).play();
            return;
        }

        int cals = Integer.parseInt(calText);
        int p = getIntSafe(proteinField.getText());
        int c = getIntSafe(carbsField.getText());
        int f = getIntSafe(fatField.getText());

        addFoodItem(new Food(name, cals, p, c, f));

        clearInputs();
        new SlideInLeft(foodListView).play();
        foodNameField.requestFocus();
    }

    private void addFoodItem(Food item) {
        foodData.add(item);
        saveSystem(); // SAVE AUTOMATICALLY
        updateStats();
        suggestionsListView.refresh();
    }

    @FXML
    protected void onUpdateGoal() {
        try {
            dailyTarget = Integer.parseInt(targetField.getText());
            saveSystem(); // SAVE AUTOMATICALLY
            updateStats();
            new Pulse(caloriePieChart).play();
        } catch (Exception e) {
            new Shake(targetField).play();
        }
    }

    @FXML
    protected void onResetData() {
        // Clear Memory
        foodData.clear();
        dailyTarget = 2000;
        targetField.setText("2000");

        // Delete File
        File file = new File(SAVE_FILE);
        if (file.exists()) {
            file.delete();
        }

        updateStats();
        suggestionsListView.refresh();
        new Shake(mainContainer).play(); // Visual feedback
    }

    // --- SAVING SYSTEM ---
    private void saveSystem() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(SAVE_FILE))) {
            oos.writeInt(dailyTarget);
            oos.writeObject(new ArrayList<>(foodData)); // Save list as ArrayList
        } catch (IOException e) {
            System.out.println("Could not save data: " + e.getMessage());
        }
    }

    private void loadSystem() {
        File file = new File(SAVE_FILE);
        if (!file.exists()) return;

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            dailyTarget = ois.readInt();
            List<Food> savedList = (List<Food>) ois.readObject();
            foodData.setAll(savedList);
        } catch (Exception e) {
            System.out.println("Could not load data: " + e.getMessage());
        }
    }

    @FXML
    protected void onCalculateBMI() {
        try {
            double w = Double.parseDouble(weightField.getText());
            double h = Double.parseDouble(heightField.getText());
            double bmi = w / (h * h);

            String category = (bmi < 18.5) ? "Underweight" : (bmi < 24.9) ? "Normal" : "Overweight";
            String color = (bmi >= 18.5 && bmi <= 24.9) ? "#4CAF50" : "#FF5252";

            bmiResultLabel.setText(String.format("BMI: %.1f (%s)", bmi, category));
            bmiResultLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            new Bounce(bmiResultLabel).play();

        } catch (Exception e) {
            bmiResultLabel.setText("Enter valid numbers!");
            new Shake(bmiResultLabel).play();
        }
    }

    private void updateStats() {
        int total = foodData.stream().mapToInt(Food::calories).sum();
        int left = Math.max(0, dailyTarget - total);
        boolean isOverLimit = total > dailyTarget;

        if (isOverLimit) {
            totalCaloriesLabel.setText(total + " / " + dailyTarget + " (OVER LIMIT!)");
            totalCaloriesLabel.setStyle("-fx-text-fill: #D32F2F; -fx-font-weight: bold;");
        } else {
            totalCaloriesLabel.setText(total + " / " + dailyTarget + " kcal");
            totalCaloriesLabel.setStyle("-fx-text-fill: #4CAF50; -fx-font-weight: bold;");
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList(
                new PieChart.Data("Eaten", total),
                new PieChart.Data("Left", left)
        );
        caloriePieChart.setData(pieData);

        String eatenColor = isOverLimit ? "#D32F2F" : "#4CAF50";
        String leftColor = "#111111";

        for (PieChart.Data d : caloriePieChart.getData()) {
            Node n = d.getNode();
            if (n != null) {
                if (d.getName().equals("Eaten")) {
                    n.setStyle("-fx-pie-color: " + eatenColor + ";");
                } else {
                    n.setStyle("-fx-pie-color: " + leftColor + ";");
                }
            }
        }
    }

    private int getIntSafe(String val) {
        try { return Integer.parseInt(val); } catch (Exception e) { return 0; }
    }

    private void clearInputs() {
        foodNameField.clear(); caloriesField.clear();
        proteinField.clear(); carbsField.clear(); fatField.clear();
    }

    private void loadAllSuggestions() {
        suggestionData.add(new Food("Oatmeal (1 cup)", 150, 5, 27, 3));
        suggestionData.add(new Food("Boiled Egg (2)", 140, 12, 1, 10));
        suggestionData.add(new Food("Greek Yogurt", 100, 10, 3, 0));
        suggestionData.add(new Food("Chicken Breast", 165, 31, 0, 3));
        suggestionData.add(new Food("Salmon Fillet", 350, 35, 0, 20));
        suggestionData.add(new Food("Tuna Salad", 190, 25, 5, 8));
        suggestionData.add(new Food("Steak (6oz)", 450, 40, 0, 30));
        suggestionData.add(new Food("Banana", 105, 1, 27, 0));
        suggestionData.add(new Food("Apple", 95, 0, 25, 0));
        suggestionData.add(new Food("Pizza Slice", 285, 12, 36, 10));
    }

    private ListCell<Food> createFoodCell(boolean allowDelete) {
        return new ListCell<>() {
            @Override
            protected void updateItem(Food item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null); setGraphic(null);
                    setStyle("-fx-background-color: transparent; -fx-padding: 5;");
                } else {
                    HBox row = new HBox(10);
                    row.setAlignment(Pos.CENTER_LEFT);

                    String style = "-fx-background-color: #505050; -fx-padding: 10; -fx-background-radius: 10;";

                    if (!allowDelete && foodData.contains(item)) {
                        style += "-fx-border-color: #4CAF50; -fx-border-width: 2px; -fx-border-radius: 10;";
                    }

                    row.setStyle(style);

                    VBox info = new VBox(2);
                    Label nameLbl = new Label(item.name());
                    nameLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");

                    String macroText = (item.p() == 0 && item.c() == 0 && item.f() == 0)
                            ? "Quick Add"
                            : String.format("P: %dg | C: %dg | F: %dg", item.p(), item.c(), item.f());
                    Label macroLbl = new Label(macroText);
                    macroLbl.setStyle("-fx-text-fill: #AAAAAA; -fx-font-size: 11px;");
                    info.getChildren().addAll(nameLbl, macroLbl);

                    Region spacer = new Region();
                    HBox.setHgrow(spacer, Priority.ALWAYS);

                    Label calLbl = new Label(item.calories() + " kcal");
                    calLbl.setStyle("-fx-text-fill: #D32F2F; -fx-font-weight: bold;");

                    row.getChildren().addAll(info, spacer, calLbl);

                    if (allowDelete) {
                        Button delBtn = new Button("✖");
                        delBtn.setStyle("-fx-background-color: transparent; -fx-text-fill: #999; -fx-font-size: 12px;");
                        delBtn.setOnAction(e -> {
                            foodData.remove(item);
                            saveSystem(); // SAVE AUTOMATICALLY
                            updateStats();
                            suggestionsListView.refresh();
                        });
                        row.getChildren().add(delBtn);
                    }
                    setGraphic(row);
                }
            }
        };
    }
}