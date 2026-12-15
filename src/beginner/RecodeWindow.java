package beginner;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Pagination;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** 오목 게임의 플레이어 전적을 보여주는 창. */
public class RecodeWindow extends Application {
    private static final String BACKGROUND = "#F4F6FA";
    private static final String CARD = "#FFFFFF";
    private static final String ACCENT = "#2563EB";
    private static final String WIN = "#16A34A";
    private static final String LOSS = "#DC2626";
    private static final String MUTED = "#64748B";
    private static final DateTimeFormatter DISPLAY_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ObservableList<DisplayMatchRecord> allMatches = FXCollections.observableArrayList();
    private final MatchRecordRepository recordRepository = new MatchRecordRepository();
    private final TableView<DisplayMatchRecord> table = new TableView<>();
    private final Pagination pagination = new Pagination(1, 0);
    private ComboBox<String> resultFilter;
    private DatePicker datePicker;
    private TextField opponentFilter;
    private List<DisplayMatchRecord> filteredMatches = List.of();
    private static final int PAGE_SIZE = 5;
    private Label totalGamesValue;
    private Label winsValue;
    private Label lossesValue;
    private Label winRateValue;
    private Region winRateFill;
    private HBox winRateBar;
    private boolean recordsLoaded;

    /** OmokApp에서 같은 JavaFX 실행기 안에 전적 창을 연다. */
    public static void open(Window owner) {
        RecodeWindow window = new RecodeWindow();
        Stage stage = new Stage();
        if (owner != null) stage.initOwner(owner);
        window.start(stage);
    }

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: " + BACKGROUND + ";");
        root.setTop(createHeader(stage));
        root.setCenter(createCenter());
        root.setBottom(createFooter(stage));

        refreshMatches();
        Scene scene = new Scene(root, 1000, 760);
        stage.setTitle("오목 게임 전적");
        stage.setMinWidth(780);
        stage.setMinHeight(650);
        stage.setScene(scene);
        stage.show();
    }

    private HBox createHeader(Stage stage) {
        Label title = new Label("오목 게임 전적");
        title.setStyle("-fx-text-fill: #1F2937; -fx-font-size: 22px; -fx-font-weight: bold;");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button close = new Button("닫기");
        close.setStyle(buttonStyle(false));
        close.setOnAction(event -> stage.close());

        HBox header = new HBox(12, title, spacer, close);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 24, 14, 24));
        return header;
    }

    private VBox createCenter() {
        HBox profile = createProfileCard();
        GridPane statistics = createStatisticsCard();
        VBox records = createRecordsCard();

        VBox center = new VBox(16, profile, statistics, records);
        center.setPadding(new Insets(10, 24, 18, 24));
        VBox.setVgrow(records, Priority.ALWAYS);
        return center;
    }

    private HBox createProfileCard() {
        Circle avatar = new Circle(36, Color.web(ACCENT));

        Label nickname = new Label("Player01");
        nickname.setStyle("-fx-text-fill: #1F2937; -fx-font-size: 20px; -fx-font-weight: bold;");
        Label userId = new Label("ID : user001");
        userId.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 13px;");
        Label status = new Label("● 온라인");
        status.setStyle("-fx-text-fill: " + WIN + "; -fx-font-size: 12px; -fx-font-weight: bold;");
        VBox info = new VBox(5, nickname, userId, status);
        info.setAlignment(Pos.CENTER_LEFT);

        HBox card = new HBox(18, avatar, info);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(18));
        card.setStyle(cardStyle());
        return card;
    }

    private GridPane createStatisticsCard() {
        GridPane stats = new GridPane();
        stats.setHgap(14);
        stats.setVgap(12);
        stats.setPadding(new Insets(18));
        stats.setStyle(cardStyle());

        totalGamesValue = addStatistic(stats, 0, "전체 경기", "0", "");
        winsValue = addStatistic(stats, 1, "승리", "0", WIN);
        lossesValue = addStatistic(stats, 2, "패배", "0", LOSS);

        Label rateLabel = new Label("승률");
        rateLabel.setStyle("-fx-text-fill: #1F2937; -fx-font-size: 13px; -fx-font-weight: bold;");
        winRateValue = new Label("0.0%");
        winRateValue.setStyle("-fx-text-fill: " + ACCENT + "; -fx-font-size: 20px; -fx-font-weight: bold;");
        VBox rateDisplay = new VBox(4, rateLabel, winRateValue);
        HBox.setHgrow(rateDisplay, Priority.ALWAYS);
        winRateFill = new Region();
        winRateFill.setMaxWidth(Double.MAX_VALUE);
        winRateFill.setStyle("-fx-background-color: " + ACCENT + "; -fx-background-radius: 7;");
        winRateBar = new HBox(winRateFill);
        winRateBar.setAlignment(Pos.CENTER_LEFT);
        winRateBar.setMaxWidth(Double.MAX_VALUE);
        winRateBar.setPrefHeight(14);
        winRateBar.setStyle("-fx-background-color: #E8EDF5; -fx-background-radius: 7; -fx-border-color: #CBD5E1; -fx-border-radius: 7;");
        winRateFill.prefWidthProperty().bind(winRateBar.widthProperty().subtract(2).multiply(0));
        Label zero = new Label("0%"); zero.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 10px;");
        Label hundred = new Label("100%"); hundred.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 10px;");
        Region scaleSpacer = new Region(); HBox.setHgrow(scaleSpacer, Priority.ALWAYS);
        HBox scale = new HBox(zero, scaleSpacer, hundred);
        VBox rateGraph = new VBox(5, winRateBar, scale);
        stats.add(rateDisplay, 0, 2, 3, 1);
        stats.add(rateGraph, 0, 3, 3, 1);
        return stats;
    }

    private Label addStatistic(GridPane grid, int column, String labelText, String value, String color) {
        Label label = new Label(labelText);
        label.setStyle("-fx-text-fill: " + MUTED + "; -fx-font-size: 12px;");
        Label number = new Label(value);
        number.setStyle("-fx-text-fill: " + (color.isEmpty() ? "#1F2937" : color)
                + "; -fx-font-size: 22px; -fx-font-weight: bold;");
        VBox item = new VBox(5, label, number);
        grid.add(item, column, 0);
        GridPane.setHgrow(item, Priority.ALWAYS);
        return number;
    }

    private VBox createRecordsCard() {
        Label heading = new Label("경기 기록");
        heading.setStyle("-fx-text-fill: #1F2937; -fx-font-size: 16px; -fx-font-weight: bold;");

        resultFilter = new ComboBox<>(FXCollections.observableArrayList("전체 결과", "승리", "패배", "무승부"));
        resultFilter.getSelectionModel().selectFirst();
        resultFilter.setStyle(fieldStyle());
        resultFilter.setOnAction(event -> refreshMatches());

        datePicker = new DatePicker();
        datePicker.setPromptText("날짜");
        datePicker.setStyle(fieldStyle());
        datePicker.valueProperty().addListener((observable, oldValue, newValue) -> refreshMatches());

        opponentFilter = new TextField();
        opponentFilter.setPromptText("상대 (예: 2P)");
        opponentFilter.setStyle(fieldStyle());
        opponentFilter.textProperty().addListener((observable, oldValue, newValue) -> refreshMatches());

        Button search = new Button("검색");
        search.setStyle(buttonStyle(true));
        search.setOnAction(event -> refreshMatches());
        HBox filters = new HBox(10, resultFilter, datePicker, opponentFilter, search);
        filters.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(opponentFilter, Priority.ALWAYS);

        configureTable();
        pagination.setMaxPageIndicatorCount(7);
        pagination.setStyle("-fx-page-information-visible: false;");
        pagination.currentPageIndexProperty().addListener((observable, oldValue, newValue) -> showPage(newValue.intValue()));

        VBox card = new VBox(14, heading, filters, table, pagination);
        card.setPadding(new Insets(18));
        card.setStyle(cardStyle());
        VBox.setVgrow(table, Priority.ALWAYS);
        return card;
    }

    private void configureTable() {
        TableColumn<DisplayMatchRecord, String> date = column("날짜", DisplayMatchRecord::date, 190);
        TableColumn<DisplayMatchRecord, String> opponent = column("상대", DisplayMatchRecord::opponent, 180);
        TableColumn<DisplayMatchRecord, String> result = column("결과", DisplayMatchRecord::result, 100);
        result.setCellFactory(column -> new javafx.scene.control.TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                String color = "승리".equals(item) ? WIN : "패배".equals(item) ? LOSS : MUTED;
                setStyle(empty ? "" : "-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
        TableColumn<DisplayMatchRecord, String> color = column("돌 색", DisplayMatchRecord::stone, 100);
        TableColumn<DisplayMatchRecord, String> duration = column("플레이 시간", DisplayMatchRecord::duration, 130);
        table.getColumns().setAll(date, opponent, result, color, duration);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        table.setPlaceholder(new Label("표시할 경기 기록이 없습니다."));
        table.skinProperty().addListener((observable, oldSkin, newSkin) ->
                javafx.application.Platform.runLater(this::styleTableHeaders));
        table.sceneProperty().addListener((observable, oldScene, newScene) ->
                javafx.application.Platform.runLater(this::styleTableHeaders));
        table.setStyle("-fx-background-color: transparent; -fx-control-inner-background: " + CARD
                + "; -fx-text-background-color: #1F2937; -fx-border-color: #D8E0EA; -fx-border-radius: 8;"
                + " -fx-table-header-border-color: #D8E0EA; -fx-table-header-background-color: #EAF0F8;");
    }

    private void styleTableHeaders() {
        table.lookupAll(".column-header").forEach(node -> {
            node.setStyle("-fx-background-color: #EAF0F8; -fx-size: 36px; -fx-border-color: #D8E0EA;");
            node.lookupAll(".label").forEach(label ->
                    label.setStyle("-fx-text-fill: #1F2937; -fx-font-weight: bold;"));
        });
        table.lookupAll(".column-header-background").forEach(node ->
                node.setStyle("-fx-background-color: #EAF0F8;"));
    }

    private TableColumn<DisplayMatchRecord, String> column(String title,
                                                       java.util.function.Function<DisplayMatchRecord, String> getter,
                                                       double width) {
        TableColumn<DisplayMatchRecord, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new SimpleStringProperty(getter.apply(data.getValue())));
        column.setPrefWidth(width);
        return column;
    }

    private VBox createFooter(Stage stage) {
        Button close = new Button("닫기");
        close.setStyle(buttonStyle(false));
        close.setOnAction(event -> stage.close());
        HBox actions = new HBox(close);
        actions.setAlignment(Pos.CENTER_RIGHT);

        VBox footer = new VBox(actions);
        footer.setPadding(new Insets(0, 24, 20, 24));
        return footer;
    }

    private void refreshMatches() {
        if (table.getColumns().isEmpty()) return;
        loadMatches();
        String result = resultFilter == null || resultFilter.getValue() == null ? "전체 결과" : resultFilter.getValue();
        String opponent = opponentFilter == null ? "" : opponentFilter.getText().trim().toLowerCase(Locale.ROOT);
        LocalDate date = datePicker == null ? null : datePicker.getValue();
        final String selectedResult = result;
        final String nameQuery = opponent;
        final LocalDate selectedDate = date;
        filteredMatches = allMatches.stream()
                .filter(match -> selectedResult == null || "전체 결과".equals(selectedResult) || selectedResult.equals(match.result()))
                .filter(match -> nameQuery.isEmpty() || match.opponent().toLowerCase(Locale.ROOT).contains(nameQuery))
                .filter(match -> selectedDate == null || match.date().startsWith(selectedDate.toString()))
                .collect(Collectors.toList());
        int pages = Math.max(1, (int) Math.ceil(filteredMatches.size() / (double) PAGE_SIZE));
        pagination.setPageCount(pages);
        if (pagination.getCurrentPageIndex() >= pages) pagination.setCurrentPageIndex(0);
        showPage(pagination.getCurrentPageIndex());
    }

    private void loadMatches() {
        if (recordsLoaded) return;
        recordsLoaded = true;
        try {
            List<MatchRecord> records = recordRepository.findRecent(1000);
            List<DisplayMatchRecord> loaded = new ArrayList<>();
            int wins = 0;
            int losses = 0;
            for (MatchRecord record : records) {
                String result;
                if (record.winnerPlayer() == 0) {
                    result = "무승부";
                } else if (record.winnerPlayer() == 1) {
                    result = "승리";
                    wins++;
                } else {
                    result = "패배";
                    losses++;
                }
                String stone = "BLACK".equals(record.winnerColor()) ? "흑" :
                        "WHITE".equals(record.winnerColor()) ? "백" : "-";
                String duration = String.format(Locale.ROOT, "%02d분 %02d초",
                        record.durationSeconds() / 60, record.durationSeconds() % 60);
                loaded.add(new DisplayMatchRecord(record.playedAt().format(DISPLAY_DATE_FORMAT), "2P",
                        result, stone, duration));
            }
            allMatches.setAll(loaded);
            double rate = records.isEmpty() ? 0 : wins * 100.0 / records.size();
            totalGamesValue.setText(Integer.toString(records.size()));
            winsValue.setText(Integer.toString(wins));
            lossesValue.setText(Integer.toString(losses));
            winRateValue.setText(String.format(Locale.ROOT, "%.1f%%", rate));
            winRateFill.prefWidthProperty().unbind();
            winRateFill.prefWidthProperty().bind(winRateBar.widthProperty().subtract(2).multiply(rate / 100.0));
        } catch (SQLException | IllegalStateException e) {
            allMatches.clear();
            totalGamesValue.setText("-");
            winsValue.setText("-");
            lossesValue.setText("-");
            winRateValue.setText("-");
        }
    }

    private void showPage(int page) {
        if (filteredMatches == null) return;
        int start = Math.min(page * PAGE_SIZE, filteredMatches.size());
        int end = Math.min(start + PAGE_SIZE, filteredMatches.size());
        table.setItems(FXCollections.observableArrayList(filteredMatches.subList(start, end)));
    }

    private String cardStyle() {
        return "-fx-background-color: " + CARD + "; -fx-background-radius: 14; -fx-border-radius: 14;";
    }

    private String fieldStyle() {
        return "-fx-background-color: #FFFFFF; -fx-text-fill: #1F2937; -fx-prompt-text-fill: " + MUTED
                + "; -fx-background-radius: 8; -fx-border-radius: 8; -fx-border-color: #D8E0EA;";
    }

    private String buttonStyle(boolean primary) {
        return primary
                ? "-fx-background-color: " + ACCENT + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 8;"
                : "-fx-background-color: #EAF0F8; -fx-text-fill: #1F2937; -fx-background-radius: 8;";
    }

    private record DisplayMatchRecord(String date, String opponent, String result, String stone, String duration) { }

    public static void main(String[] args) {
        launch(args);
    }
}
