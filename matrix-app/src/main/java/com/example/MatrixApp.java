package com.example;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

import java.util.Arrays;
import java.util.Random;

/**
 * Лабораторная работа №1
 * Разработка многопоточного приложения с графическим интерфейсом.
 * Алгоритм: Упорядочить строки матрицы по убыванию суммы их элементов.
 */
public class MatrixApp extends Application {

    // Элементы управления
    private TextField minField;
    private TextField maxField;
    private CheckBox fractionCheckBox;
    private TextField rowsField;
    private TextField colsField;
    private Button generateButton;
    private Button processButton;
    private Label statusLabel;
    private VirtualMatrixView matrixView;

    // Данные матрицы
    private float[][] matrix;
    private double[] rowSums;
    private boolean isFractional;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Лабораторная работа №1 - Генерация больших матриц");

        // Инициализация компонентов UI с более интересными текстами (placeholder)
        minField = new TextField("0");
        minField.setPromptText("Мин. число");
        minField.setPrefWidth(80);

        maxField = new TextField("100");
        maxField.setPromptText("Макс. число");
        maxField.setPrefWidth(80);

        fractionCheckBox = new CheckBox("Дробные числа");

        rowsField = new TextField("1000");
        rowsField.setPromptText("Строк");
        rowsField.setPrefWidth(80);

        colsField = new TextField("1000");
        colsField.setPromptText("Столбцов");
        colsField.setPrefWidth(80);

        generateButton = new Button("Сгенерировать");
        processButton = new Button("Упорядочить строки (по убыванию суммы)");
        processButton.setDisable(true); // Отключаем до генерации

        statusLabel = new Label("Готов к работе. Укажите параметры и нажмите «Сгенерировать».");
        statusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold; -fx-font-size: 14px;");

        matrixView = new VirtualMatrixView();
        VBox.setVgrow(matrixView, Priority.ALWAYS); // Чтобы таблица занимала все свободное место

        // Панель настроек (верхняя часть)
        HBox topPanel = new HBox(15);
        topPanel.setPadding(new Insets(15));
        topPanel.setAlignment(Pos.CENTER_LEFT);
        topPanel.setStyle("-fx-background-color: #0f172a; -fx-border-color: #1e293b; -fx-border-width: 0 0 2 0;");

        Label rowsLabel = new Label("Строк:");
        Label colsLabel = new Label("Столбцов:");
        Label minLabel = new Label("Мин:");
        Label maxLabel = new Label("Макс:");

        topPanel.getChildren().addAll(
                rowsLabel, rowsField,
                colsLabel, colsField,
                minLabel, minField,
                maxLabel, maxField,
                fractionCheckBox,
                generateButton,
                processButton);

        // Панель статуса (нижняя часть)
        HBox bottomPanel = new HBox(10);
        bottomPanel.setPadding(new Insets(10));
        bottomPanel.setAlignment(Pos.CENTER_LEFT);
        bottomPanel.setStyle("-fx-background-color: #0f172a; -fx-border-color: #1e293b; -fx-border-width: 2 0 0 0;");
        Label statusPrefix = new Label("Статус:");
        bottomPanel.getChildren().addAll(statusPrefix, statusLabel);

        // Основной контейнер
        VBox root = new VBox();
        root.setStyle("-fx-background-color: #1e293b;"); // Темно-синяя глубокая тема
        root.getChildren().addAll(topPanel, matrixView, bottomPanel);

        // Логика нажатия кнопок
        generateButton.setOnAction(e -> startGeneration());
        processButton.setOnAction(e -> startProcessing());

        // Настройка сцены
        Scene scene = new Scene(root, 1100, 650);
        scene.getStylesheets().add(createOceanicThemeCss()); // Применяем океаническую тему
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    /**
     * Запуск генерации матрицы в отдельном потоке
     */
    private void startGeneration() {
        try {
            int rows = Integer.parseInt(rowsField.getText());
            int cols = Integer.parseInt(colsField.getText());
            float min = Float.parseFloat(minField.getText());
            float max = Float.parseFloat(maxField.getText());
            boolean useFractions = fractionCheckBox.isSelected();

            if (min >= max || rows <= 0 || cols <= 0) {
                showAlert("Ошибка ввода", "Проверьте правильность введенных данных (размеры > 0, мин < макс).");
                return;
            }

            // Блокируем кнопки
            generateButton.setDisable(true);
            generateButton.setText("Выполняю генерацию...");
            processButton.setDisable(true);
            statusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 14px;"); // Оранжевый
                                                                                                         // цвет
            statusLabel.setText("Генерация матрицы " + rows + "x" + cols + "...");

            // --- ОТДЕЛЬНЫЙ ПОТОК ---
            Thread genThread = new Thread(() -> {
                float[][] newMatrix;
                double[] newSums = new double[rows];

                try {
                    newMatrix = new float[rows][cols];
                } catch (OutOfMemoryError e) {
                    Platform.runLater(() -> {
                        statusLabel.setStyle("-fx-text-fill: #ef4444; -fx-font-weight: bold; -fx-font-size: 14px;"); // Красный
                        statusLabel.setText("Ошибка: Недостаточно памяти! Уменьшите размеры.");
                        resetButtons();
                    });
                    return;
                }

                Random random = new Random();
                for (int i = 0; i < rows; i++) {
                    double rowSum = 0;
                    for (int j = 0; j < cols; j++) {
                        float val = min + random.nextFloat() * (max - min);
                        if (!useFractions) {
                            val = Math.round(val);
                        }
                        newMatrix[i][j] = val;
                        rowSum += val;
                    }
                    newSums[i] = rowSum;
                }

                // Обновление UI
                Platform.runLater(() -> {
                    matrix = newMatrix;
                    rowSums = newSums;
                    isFractional = useFractions;
                    matrixView.setMatrix(matrix, rowSums, isFractional);

                    statusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold; -fx-font-size: 14px;"); // Зеленый
                    statusLabel.setText("Генерация успешно завершена! Можно упорядочить строки.");
                    generateButton.setText("Сгенерировать");
                    generateButton.setDisable(false);
                    processButton.setDisable(false);
                });
            });

            genThread.setDaemon(true);
            genThread.start();

        } catch (NumberFormatException ex) {
            showAlert("Ошибка формата", "Пожалуйста, введите корректные числовые значения.");
        }
    }

    /**
     * Выполнение алгоритма (сортировка строк по убыванию суммы) в отдельном потоке
     */
    private void startProcessing() {
        if (matrix == null)
            return;

        generateButton.setDisable(true);
        processButton.setDisable(true);
        processButton.setText("Выполняю упорядочивание...");
        statusLabel.setStyle("-fx-text-fill: #f59e0b; -fx-font-weight: bold; -fx-font-size: 14px;");
        statusLabel.setText("Сортировка строк матрицы...");

        // --- ОТДЕЛЬНЫЙ ПОТОК ДЛЯ СОРТИРОВКИ ---
        Thread sortThread = new Thread(() -> {

            int rows = matrix.length;
            RowSum[] rowSumObjects = new RowSum[rows];

            for (int i = 0; i < rows; i++) {
                rowSumObjects[i] = new RowSum(i, matrix[i], rowSums[i]);
            }

            // Сортируем массив (по убыванию суммы)
            Arrays.sort(rowSumObjects, (a, b) -> Double.compare(b.sum, a.sum));

            // Собираем результаты
            float[][] newSortedMatrix = new float[rows][];
            double[] newSortedSums = new double[rows];
            for (int i = 0; i < rows; i++) {
                newSortedMatrix[i] = rowSumObjects[i].rowRef;
                newSortedSums[i] = rowSumObjects[i].sum;
            }

            // Применяем результат на UI
            Platform.runLater(() -> {
                matrix = newSortedMatrix;
                rowSums = newSortedSums;

                // Передаем в кастомный вьювер новые массивы
                matrixView.setMatrix(matrix, rowSums, isFractional);

                statusLabel.setStyle("-fx-text-fill: #10b981; -fx-font-weight: bold; -fx-font-size: 14px;");
                statusLabel.setText("Сортировка строк успешно завершена!");
                resetButtons();
            });
        });

        sortThread.setDaemon(true);
        sortThread.start();
    }

    private void resetButtons() {
        generateButton.setText("Сгенерировать");
        generateButton.setDisable(false);
        processButton.setText("Упорядочить строки (по убыванию суммы)");
        if (matrix != null) {
            processButton.setDisable(false);
        }
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private static class RowSum {
        int originalIndex;
        float[] rowRef;
        double sum;

        public RowSum(int originalIndex, float[] rowRef, double sum) {
            this.originalIndex = originalIndex;
            this.rowRef = rowRef;
            this.sum = sum;
        }
    }

    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Красивая темно-синяя, более современная тема на CSS
     */
    private String createOceanicThemeCss() {
        String css = """
                .root {
                    -fx-font-family: 'Segoe UI', Tahoma, Arial, sans-serif;
                }
                .label {
                    -fx-text-fill: #cbd5e1;
                }
                .button {
                    -fx-background-color: #3b82f6;
                    -fx-text-fill: white;
                    -fx-padding: 7 15 7 15;
                    -fx-font-weight: bold;
                    -fx-background-radius: 4px;
                }
                .button:hover {
                    -fx-background-color: #60a5fa;
                }
                .button:disabled {
                    -fx-text-fill: #64748b;
                    -fx-background-color: #334155;
                }
                .text-field {
                    -fx-background-color: #1e293b;
                    -fx-text-fill: white;
                    -fx-prompt-text-fill: #64748b;
                    -fx-border-color: #475569;
                    -fx-border-radius: 4px;
                    -fx-background-radius: 4px;
                }
                .text-field:focused {
                    -fx-border-color: #3b82f6;
                }
                .check-box {
                    -fx-text-fill: #cbd5e1;
                }
                .check-box .box {
                    -fx-background-color: #1e293b;
                    -fx-border-color: #475569;
                    -fx-border-radius: 3px;
                }
                .check-box:selected .mark {
                    -fx-background-color: #3b82f6;
                }
                /* Styling regular scrollbars in standard JavaFX style with customized colors */
                .scroll-bar:horizontal, .scroll-bar:vertical {
                    -fx-background-color: #0f172a;
                    -fx-border-color: #1e293b;
                }
                .scroll-bar .thumb {
                    -fx-background-color: #475569;
                    -fx-background-radius: 5px;
                }
                .scroll-bar .thumb:hover {
                    -fx-background-color: #64748b;
                }
                """;
        return "data:text/css;charset=utf-8," + css.replaceAll(" ", "%20").replaceAll("\n", "%0A");
    }
}

/**
 * Кастомный элемент UI для отображения матрицы.
 * Унаследован от BorderPane, чтобы скроллбары занимали всю ширину/высоту
 * и корректно ресайзились.
 */
class VirtualMatrixView extends BorderPane {
    private final Canvas canvas;
    private final ScrollBar vScroll;
    private final ScrollBar hScroll;
    private final Pane canvasContainer;

    private float[][] matrix;
    private double[] rowSums;
    private boolean isFractional;

    // Ширина столбца с суммами (фиксированная, не скроллится вместе со столбцами)
    private final double SUM_COL_WIDTH = 130;

    // Ширина ячейки и высота
    private final double CELL_WIDTH = 90;
    private final double CELL_HEIGHT = 30;

    // Флаг для троттлинга прорисовки (предотвращает лаги)
    private boolean redrawQueued = false;

    public VirtualMatrixView() {
        canvas = new Canvas();

        // Обертка для канваса, чтобы он растягивался
        canvasContainer = new Pane(canvas);
        canvasContainer.setStyle("-fx-background-color: #1e293b;");

        canvas.widthProperty().bind(canvasContainer.widthProperty());
        canvas.heightProperty().bind(canvasContainer.heightProperty());

        vScroll = new ScrollBar();
        hScroll = new ScrollBar();

        vScroll.setOrientation(javafx.geometry.Orientation.VERTICAL);
        hScroll.setOrientation(javafx.geometry.Orientation.HORIZONTAL);

        // Фикс лагов: через requestRedraw отрисовка происходит ровно 1 раз за фрейм
        vScroll.valueProperty().addListener((obs, oldVal, newVal) -> requestRedraw());
        hScroll.valueProperty().addListener((obs, oldVal, newVal) -> requestRedraw());

        canvas.widthProperty().addListener((obs, oldVal, newVal) -> updateScrollBoundsAndDraw());
        canvas.heightProperty().addListener((obs, oldVal, newVal) -> updateScrollBoundsAndDraw());

        // Распределяем элементы
        setCenter(canvasContainer);
        setRight(vScroll);
        setBottom(hScroll);
    }

    public void setMatrix(float[][] newMatrix, double[] sums, boolean fractional) {
        this.matrix = newMatrix;
        this.rowSums = sums;
        this.isFractional = fractional;

        vScroll.setValue(0);
        hScroll.setValue(0);

        updateScrollBoundsAndDraw();
    }

    private void updateScrollBoundsAndDraw() {
        if (matrix != null && matrix.length > 0) {
            double totalWidth = matrix[0].length * CELL_WIDTH; // Ширина самих данных
            double totalHeight = matrix.length * CELL_HEIGHT; // Высота строк

            // Вычисляемая видимая область скроллинга (Сумма всегда слева, скроллится только
            // область данных матриц)
            double viewableWidth = canvas.getWidth() - SUM_COL_WIDTH;
            double viewableHeight = canvas.getHeight();

            vScroll.setMax(Math.max(0, totalHeight - viewableHeight));
            vScroll.setVisibleAmount((viewableHeight / totalHeight) * vScroll.getMax());

            hScroll.setMax(Math.max(0, totalWidth - viewableWidth));
            hScroll.setVisibleAmount((viewableWidth / totalWidth) * hScroll.getMax());
        } else {
            vScroll.setMax(0);
            hScroll.setMax(0);
        }
        requestRedraw();
    }

    /**
     * Ограничивает частоту вызовов redraw, тем самым устраняя зависания
     * при быстром перетаскивании ползунка на больших матрицах.
     */
    private void requestRedraw() {
        if (!redrawQueued && canvas.getWidth() > 0 && canvas.getHeight() > 0) {
            redrawQueued = true;
            Platform.runLater(() -> {
                redraw();
                redrawQueued = false;
            });
        }
    }

    private void redraw() {
        GraphicsContext gc = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();

        // Очищаем фон (цвет #1e293b)
        gc.setFill(Color.web("#1e293b"));
        gc.fillRect(0, 0, w, h);

        if (matrix == null || matrix.length == 0) {
            gc.setFill(Color.web("#64748b"));
            gc.setFont(Font.font(16));
            gc.fillText("Матрица не сгенерирована", 20, 30);
            return;
        }

        double scrollX = hScroll.getValue();
        double scrollY = vScroll.getValue();

        int startCol = Math.max(0, (int) (scrollX / CELL_WIDTH));
        int startRow = Math.max(0, (int) (scrollY / CELL_HEIGHT));

        // Вычисляем сколько столбцов и строк влезет на экран
        double areaWidthForCols = w - SUM_COL_WIDTH;
        int endCol = Math.min(matrix[0].length, startCol + (int) (areaWidthForCols / CELL_WIDTH) + 2);
        int endRow = Math.min(matrix.length, startRow + (int) (h / CELL_HEIGHT) + 2);

        gc.setFont(Font.font("Consolas", 14));
        gc.setLineWidth(1.0);

        // Сначала рисуем ячейки матрицы, которые скроллятся по X
        for (int row = startRow; row < endRow; row++) {
            double y = row * CELL_HEIGHT - scrollY;

            // Сетка строки (горизонтальная линия)
            gc.setStroke(Color.web("#334155"));
            gc.strokeLine(0, y, w, y);

            for (int col = startCol; col < endCol; col++) {
                double x = SUM_COL_WIDTH + (col * CELL_WIDTH) - scrollX;

                // Сетка столбца (вертикальная линия)
                gc.strokeLine(x, 0, x, h);

                // Значение
                float val = matrix[row][col];
                String text;

                // Быстрое преобразование float
                if (isFractional) {
                    text = String.valueOf(Math.round(val * 100f) / 100f);
                } else {
                    text = String.valueOf((int) val);
                }

                gc.setFill(Color.web("#cbd5e1")); // Светло-серый
                gc.fillText(text, x + 8, y + 20);
            }
        }

        // Поверх скроллящейся зоны перерисовываем область, где стоит колонка "СУММА"
        // Она должна быть зафиксирована (frozen)
        gc.setFill(Color.web("#0f172a")); // Темнее фон для колонки "Сумма"
        gc.fillRect(0, 0, SUM_COL_WIDTH, h);

        gc.setStroke(Color.web("#334155"));
        gc.strokeLine(SUM_COL_WIDTH, 0, SUM_COL_WIDTH, h);

        gc.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        for (int row = startRow; row < endRow; row++) {
            double y = row * CELL_HEIGHT - scrollY;
            gc.strokeLine(0, y, SUM_COL_WIDTH, y);

            // Получаем прекалькулированную сумму
            double rs = rowSums[row];
            String text = isFractional ? String.format("%.2f", rs) : String.valueOf((long) rs);

            // Зеленый цвет для суммы
            gc.setFill(Color.web("#10b981"));
            gc.fillText("Σ: " + text, 10, y + 20);
        }
    }
}
