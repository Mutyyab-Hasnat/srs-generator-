
package com.srsgen.ui;

import com.srsgen.export.PdfExporter;
import com.srsgen.llm.ProviderChain;
import com.srsgen.llm.Providers;
import com.srsgen.model.Srs;
import com.srsgen.service.SrsGenerator;
import java.awt.Desktop;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** The JavaFX screen: input panel on the left, results (dashboard + diagrams) on the right. */
public class MainView {
    private static final String EXAMPLE = "A hospital appointment system where patients book doctors online, "
            + "receptionists manage schedules, doctors view their daily list and add prescriptions, and admins "
            + "generate monthly reports. It must send SMS reminders and work well on mobile browsers.";
    private static final String[] STAT_NAMES = {"Functional", "Non-functional", "Actors", "Use cases", "Classes"};
    private static final int MIN_SCENARIO_LENGTH = 25;

    private final Stage stage;
    private final BorderPane root = new BorderPane();
    private final TextArea scenario = new TextArea();
    private final Button generate = new Button("Generate SRS");
    private final Button download = new Button("Download PDF");
    private final ProgressBar bar = new ProgressBar(0);
    private final Label status = new Label("Describe your project and press Generate.");
    private final Label[] stats = new Label[STAT_NAMES.length];
    private final VBox summary = new VBox(6);
    private final ImageView useCaseView = new ImageView();
    private final ImageView classView = new ImageView();
    private Srs current;

    public MainView(Stage stage) {
        this.stage = stage;
        root.setPadding(new Insets(18));
        root.setLeft(buildInputPanel());
        TabPane results = buildResultTabs();
        BorderPane.setMargin(results, new Insets(0, 0, 0, 18));
        root.setCenter(results);
    }

    public Parent getRoot() {
        return root;
    }

    // ------------------------------------------------------------------ layout

    private VBox buildInputPanel() {
        Label title = new Label("SRS Generator");
        title.getStyleClass().add("title-1");
        Label subtitle = mutedLabel("Describe what you want to build. The AI derives the vision, scope, "
                + "requirements, use cases and class diagram.");

        scenario.setWrapText(true);
        scenario.setPromptText("e.g. A library system where students borrow books...");
        VBox.setVgrow(scenario, Priority.ALWAYS);

        ProviderChain chain = Providers.fromConfig();
        Label providers = mutedLabel(chain.isEmpty()
                ? "No API key found - check config.properties"
                : "AI providers: " + chain.name());

        Button example = new Button("Use an example");
        example.setOnAction(e -> scenario.setText(EXAMPLE));
        generate.getStyleClass().add("accent");
        generate.setOnAction(e -> startGeneration());
        download.setDisable(true);
        download.setOnAction(e -> savePdf());
        for (Button b : new Button[] {example, generate, download}) b.setMaxWidth(Double.MAX_VALUE);
        bar.setMaxWidth(Double.MAX_VALUE);
        status.setWrapText(true);
        status.getStyleClass().add("text-muted");

        VBox box = new VBox(10, title, subtitle, scenario, providers, example, generate, download, bar, status);
        box.setPrefWidth(400);
        box.setMinWidth(400);
        return box;
    }

    private TabPane buildResultTabs() {
        TabPane tabs = new TabPane(
                new Tab("Dashboard", buildDashboard()),
                new Tab("Use Case Diagram", diagramPane(useCaseView)),
                new Tab("Class Diagram", diagramPane(classView)));
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        return tabs;
    }

    private VBox buildDashboard() {
        HBox cards = new HBox(12);
        for (int i = 0; i < STAT_NAMES.length; i++) {
            VBox card = createStatCard(STAT_NAMES[i], i);
            HBox.setHgrow(card, Priority.ALWAYS);
            card.setMaxWidth(Double.MAX_VALUE);
            cards.getChildren().add(card);
        }
        summary.setPadding(new Insets(8));
        summary.getChildren().add(mutedLabel("Your key results will appear here: vision, scope, main actors "
                + "and the most important requirements. The full document is in the PDF."));
        ScrollPane scroll = new ScrollPane(summary);
        scroll.setFitToWidth(true);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        VBox box = new VBox(14, cards, scroll);
        box.setPadding(new Insets(14, 0, 0, 0));
        return box;
    }

    private VBox createStatCard(String caption, int index) {
        Label value = new Label("-");
        value.getStyleClass().add("stat-value");
        stats[index] = value;
        VBox card = new VBox(2, value, mutedLabel(caption));
        card.getStyleClass().add("stat-card");
        return card;
    }

    private ScrollPane diagramPane(ImageView view) {
        view.setPreserveRatio(true);
        StackPane holder = new StackPane(view);
        holder.getStyleClass().add("diagram-pane");
        holder.setPadding(new Insets(12));
        ScrollPane pane = new ScrollPane(holder);
        pane.setFitToWidth(true);
        pane.setFitToHeight(true);
        pane.setPannable(true);
        return pane;
    }

    // ------------------------------------------------------------ generation

    private void startGeneration() {
        String text = scenario.getText().trim();
        if (text.length() < MIN_SCENARIO_LENGTH) {
            showAlert(Alert.AlertType.INFORMATION, "Scenario too short",
                    "Please describe your project in a few sentences.");
            return;
        }
        ProviderChain chain = Providers.fromConfig();
        if (chain.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "API key missing", "No API key found.\n"
                    + "Copy config.properties.example to config.properties and add a free Groq or Gemini key.");
            return;
        }
        Task<Srs> task = createTask(chain, text);
        setBusy(true);
        bar.progressProperty().bind(task.progressProperty());
        status.textProperty().bind(task.messageProperty());
        task.setOnSucceeded(e -> {
            finishTask();
            showResult(task.getValue());
        });
        task.setOnFailed(e -> {
            finishTask();
            bar.setProgress(0);
            status.setText("Generation failed.");
            showAlert(Alert.AlertType.ERROR, "Generation failed", String.valueOf(task.getException().getMessage()));
        });
        Thread worker = new Thread(task, "srs-generator");
        worker.setDaemon(true);
        worker.start();
    }

    private Task<Srs> createTask(ProviderChain chain, String text) {
        return new Task<>() {
            @Override
            protected Srs call() throws Exception {
                return new SrsGenerator(chain).generate(text, (step, total, msg) -> {
                    updateProgress(step, total);
                    updateMessage(msg);
                });
            }
        };
    }

    private void finishTask() {
        bar.progressProperty().unbind();
        status.textProperty().unbind();
        setBusy(false);
    }

    private void setBusy(boolean busy) {
        generate.setDisable(busy);
        scenario.setDisable(busy);
        download.setDisable(busy || current == null);
    }

    // --------------------------------------------------------------- results

    private void showResult(Srs s) {
        current = s;
        int[] counts = {s.functional.size(), s.nonFunctional.size(), s.actors.size(), s.useCases.size(), s.classes.size()};
        for (int i = 0; i < counts.length; i++) stats[i].setText(String.valueOf(counts[i]));
        renderSummary(s);
        showDiagram(useCaseView, s.useCaseDiagram);
        showDiagram(classView, s.classDiagram);
        download.setDisable(false);
        bar.setProgress(1);
        status.setText("Done. Review the dashboard, then download the PDF.");
    }

    private void renderSummary(Srs s) {
        summary.getChildren().clear();
        Label title = new Label(s.title);
        title.getStyleClass().add("title-2");
        summary.getChildren().add(title);

        addSection("Vision");
        addText(s.vision);
        addSection("Key scope");
        s.inScope.stream().limit(5).forEach(this::addBullet);
        addSection("Main actors");
        s.actors.forEach(a -> addBullet(a.name + " - " + a.role));
        addSection("Top functional requirements");
        s.functional.stream()
                .sorted(Comparator.comparingInt(r -> rank(r.priority)))
                .limit(5)
                .forEach(r -> addBullet(r.id + "  " + r.title + "  [" + r.priority + "]"));
        addSection("Key non-functional requirements");
        Set<String> seen = new HashSet<>();
        int shown = 0;
        for (Srs.Requirement r : s.nonFunctional) {
            if (shown < 5 && seen.add(String.valueOf(r.category))) {
                addBullet(r.category + ": " + r.title);
                shown++;
            }
        }
        summary.getChildren().add(mutedLabel("This is a summary. The PDF contains every section, "
                + "all requirements, use cases and both diagrams."));
    }

    private void addSection(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-title");
        summary.getChildren().add(l);
    }

    private void addText(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        summary.getChildren().add(l);
    }

    private void addBullet(String text) {
        addText("\u2022  " + text);
    }

    private void showDiagram(ImageView view, byte[] png) {
        view.setImage(png == null ? null : new Image(new ByteArrayInputStream(png)));
    }

    private static int rank(String priority) {
        String p = priority == null ? "" : priority.toLowerCase();
        return p.startsWith("high") ? 0 : p.startsWith("med") ? 1 : 2;
    }

    // ----------------------------------------------------------------- export

    private void savePdf() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save SRS as PDF");
        chooser.setInitialFileName("SRS_" + current.title.replaceAll("[^A-Za-z0-9]+", "_") + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF document", "*.pdf"));
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        if (!file.getName().toLowerCase().endsWith(".pdf")) file = new File(file.getPath() + ".pdf");
        try {
            PdfExporter.export(current, file);
            status.setText("Saved: " + file.getName());
            openFile(file);
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Could not save the PDF", String.valueOf(ex.getMessage()));
        }
    }

    private void openFile(File file) {
        Thread opener = new Thread(() -> {
            try {
                if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file);
            } catch (Exception ignored) {
                // opening the PDF is a convenience only
            }
        });
        opener.setDaemon(true);
        opener.start();
    }

    // ---------------------------------------------------------------- helpers

    private static Label mutedLabel(String text) {
        Label l = new Label(text);
        l.setWrapText(true);
        l.getStyleClass().add("text-muted");
        return l;
    }

    private static void showAlert(Alert.AlertType type, String header, String message) {
        Alert alert = new Alert(type, message);
        alert.setHeaderText(header);
        alert.showAndWait();
    }
}
