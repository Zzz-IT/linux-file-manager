import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.effect.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleBooleanProperty;

import java.io.File;
import java.util.Collections;
import java.util.function.Consumer;

// 文件系统管理器

public class FileSystemGUI extends Application {
    private FileSystemLibrary lib = FileSystemLibrary.INSTANCE;
    private Stage primaryStage;
    private Scene loginScene, mainScene;
    private TableView<FileItem> fileTable;
    private TextField pathField;
    private Label statusLabel, userLabel;
    private String currentUser = "";
    private Image backgroundImage;
    
    // 配色方案
    private static final Color DARK_TEXT = Color.rgb(28, 28, 30);
    private static final Color ACCENT = Color.rgb(255, 59, 48);
    private static final Color SUCCESS = Color.rgb(52, 199, 89);
    private static final Color GLASS_BACKGROUND = Color.rgb(255, 255, 255, 0.15);
    private static final Color BUTTON_GLASS_BACKGROUND = Color.rgb(150, 150, 150, 0.3);
    
    // 字体定义
    private static final Font TITLE_FONT = Font.font("Noto Sans", FontWeight.BOLD, 24);
    private static final Font BODY_FONT = Font.font("Noto Sans", FontWeight.BOLD, 13);
    private static final Font SMALL_FONT = Font.font("Noto Sans", 11);
    
    // 文件项数据模型
    public static class FileItem {
        private final SimpleStringProperty name;
        private final SimpleStringProperty type;
        private final SimpleLongProperty size;
        private final SimpleBooleanProperty isDirectory;
        
        public FileItem(String name, String type, long size, boolean isDirectory) {
            this.name = new SimpleStringProperty(name);
            this.type = new SimpleStringProperty(type);
            this.size = new SimpleLongProperty(size);
            this.isDirectory = new SimpleBooleanProperty(isDirectory);
        }
        
        public String getName() { return name.get(); }
        public String getType() { return type.get(); }
        public long getSize() { return size.get(); }
        public boolean isDirectory() { return isDirectory.get(); }
        
        public SimpleStringProperty nameProperty() { return name; }
        public SimpleStringProperty typeProperty() { return type; }
        public SimpleLongProperty sizeProperty() { return size; }
        public SimpleBooleanProperty isDirectoryProperty() { return isDirectory; }
    }
    
    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        lib.fs_init();
        loadBackgroundImage();
        createLoginScene();
        
        primaryStage.setTitle("文件系统管理器");
        primaryStage.setWidth(900);
        primaryStage.setHeight(650);
        primaryStage.centerOnScreen();
        primaryStage.setScene(loginScene);
        primaryStage.show();
    }
    
    private void loadBackgroundImage() {
        try {
            File file = new File("macos_wallpaper.jpg");
            backgroundImage = new Image(file.toURI().toURL().toString(), true);
        } catch (Exception e) {
            System.err.println("无法加载背景图片: " + e.getMessage());
        }
    }
    
    private ImageView createResponsiveBackground(StackPane parent) {
        ImageView backgroundView = new ImageView(backgroundImage);
        backgroundView.fitWidthProperty().bind(parent.widthProperty());
        backgroundView.fitHeightProperty().bind(parent.heightProperty());
        backgroundView.setPreserveRatio(false);
        return backgroundView;
    }
    
    private ImageView createBlurredBackground(StackPane parent) {
        ImageView blurredView = new ImageView(backgroundImage);
        blurredView.fitWidthProperty().bind(parent.widthProperty());
        blurredView.fitHeightProperty().bind(parent.heightProperty());
        blurredView.setEffect(new GaussianBlur(8));
        return blurredView;
    }
    
    private StackPane createLayeredPane() {
        StackPane root = new StackPane();
        root.getChildren().addAll(
            createResponsiveBackground(root),
            createBlurredBackground(root),
            createOverlay(root)
        );
        return root;
    }
    
    private Rectangle createOverlay(StackPane parent) {
        Rectangle overlay = new Rectangle();
        overlay.widthProperty().bind(parent.widthProperty());
        overlay.heightProperty().bind(parent.heightProperty());
        overlay.setFill(Color.rgb(255, 255, 255, 0.08));
        return overlay;
    }
    
    private VBox createGlassContainer() {
        VBox container = new VBox();
        container.setBackground(new Background(new BackgroundFill(GLASS_BACKGROUND, new CornerRadii(15), Insets.EMPTY)));
        return container;
    }
    
    private void createLoginScene() {
        StackPane root = new StackPane();
        
        // 背景层
        ImageView backgroundView = new ImageView(backgroundImage);
        backgroundView.fitWidthProperty().bind(root.widthProperty());
        backgroundView.fitHeightProperty().bind(root.heightProperty());
        backgroundView.setPreserveRatio(false);
        
        // 全窗口模糊背景层
        ImageView blurredBg = new ImageView(backgroundImage);
        blurredBg.fitWidthProperty().bind(root.widthProperty());
        blurredBg.fitHeightProperty().bind(root.heightProperty());
        blurredBg.setEffect(new GaussianBlur(8));
        
        // 4:3比例的模糊遮罩
        Rectangle blurMask = new Rectangle();
        blurMask.widthProperty().bind(root.widthProperty().multiply(0.6));
        blurMask.heightProperty().bind(root.widthProperty().multiply(0.45)); // 4:3比例
        blurMask.setFill(Color.rgb(255, 255, 255, 0.1));
        blurMask.setEffect(new GaussianBlur(15));
        
        // 登录卡片
        VBox loginCard = new VBox(20);
        loginCard.setAlignment(Pos.CENTER);
        loginCard.setPadding(new Insets(40));
        loginCard.setMaxWidth(400);
        loginCard.setMaxHeight(450);
        loginCard.setBackground(new Background(new BackgroundFill(GLASS_BACKGROUND, new CornerRadii(20), Insets.EMPTY)));
        loginCard.setEffect(new DropShadow(8, Color.rgb(0, 0, 0, 0.3)));
        
        Label titleLabel = new Label("登录系统");
        titleLabel.setFont(TITLE_FONT);
        titleLabel.setTextFill(DARK_TEXT);
        
        TextField userField = createModernTextField("用户名");
        PasswordField passField = createModernPasswordField("密码");
        Button loginBtn = createGlassButton("登录");
        Button regBtn = createGlassButton("注册新用户");
        
        loginBtn.setPrefWidth(200);
        regBtn.setPrefWidth(200);
        
        loginBtn.setOnAction(e -> {
            if (lib.fs_login(userField.getText(), passField.getText()) == 1) {
                currentUser = userField.getText();
                createMainScene();
                primaryStage.setScene(mainScene);
            } else {
                showNotification("登录失败，请检查用户名和密码", ACCENT);
            }
        });
        
        regBtn.setOnAction(e -> showRegisterDialog());
        passField.setOnAction(e -> loginBtn.fire());
        
        loginCard.getChildren().addAll(titleLabel, userField, passField, loginBtn, regBtn);
        
        root.getChildren().addAll(backgroundView, blurredBg, blurMask, loginCard);
        StackPane.setAlignment(blurMask, Pos.CENTER);
        StackPane.setAlignment(loginCard, Pos.CENTER);
        
        loginScene = new Scene(root);
    }
    
    private void createMainScene() {
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(15));
        mainContent.setSpacing(10);
        VBox.setVgrow(mainContent, Priority.ALWAYS);
        
        HBox topBar = createTopBar();
        VBox tableContainer = createFileTable();
        HBox bottomBar = createBottomBar();
        
        mainContent.getChildren().addAll(topBar, tableContainer, bottomBar);
        root.getChildren().add(mainContent);
        mainScene = new Scene(root);
        refreshFileList();
    }
    
    private HBox createTopBar() {
        HBox topBar = new HBox(10);
        topBar.setPadding(new Insets(15));
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setBackground(new Background(new BackgroundFill(GLASS_BACKGROUND, new CornerRadii(15), Insets.EMPTY)));
        
        userLabel = new Label("用户: " + currentUser);
        userLabel.setFont(BODY_FONT);
        userLabel.setTextFill(DARK_TEXT);
        
        pathField = createModernTextField("");
        pathField.setText(lib.fs_get_current_dir());
        HBox.setHgrow(pathField, Priority.ALWAYS);
        
        pathField.setOnAction(e -> {
            String path = pathField.getText().trim();
            if (!path.isEmpty() && lib.fs_change_dir(path) == 0) {
                refreshFileList();
            } else {
                showNotification("无法访问该路径", ACCENT);
                pathField.setText(lib.fs_get_current_dir());
            }
        });
        
        Button logoutBtn = createGlassButton("退出登录");
        logoutBtn.setPrefWidth(120);
        logoutBtn.setOnAction(e -> {
            lib.fs_logout();
            currentUser = "";
            primaryStage.setScene(loginScene);
        });
        
        topBar.getChildren().addAll(userLabel, pathField, logoutBtn);
        return topBar;
    }
    
    private VBox createFileTable() {
        VBox container = createGlassContainer();
        container.setPadding(new Insets(10));
        VBox.setVgrow(container, Priority.ALWAYS);
        
        fileTable = new TableView<>();
        fileTable.setPlaceholder(new Label("没有文件或目录"));
        fileTable.setBackground(Background.EMPTY);
        fileTable.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-control-inner-background: transparent;" +
            "-fx-table-header-background: rgba(255, 255, 255, 0.05);" +
            "-fx-table-cell-border-color: rgba(255, 255, 255, 0.1);" +
            "-fx-selection-bar: transparent;" +
            "-fx-selection-bar-non-focused: transparent;"
        );
        
        // 名称列
        TableColumn<FileItem, String> nameCol = new TableColumn<>("名称");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        nameCol.setPrefWidth(300);
        nameCol.setResizable(false);
        nameCol.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent rgba(255, 255, 255, 0.1) transparent transparent;" +
            "-fx-alignment: CENTER-LEFT;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #000000;" +
            "-fx-padding: 8px 12px;"
        );
        
        // 类型列
        TableColumn<FileItem, String> typeCol = new TableColumn<>("类型");
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
        typeCol.setPrefWidth(100);
        typeCol.setResizable(false);
        typeCol.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent rgba(255, 255, 255, 0.1) transparent transparent;" +
            "-fx-alignment: CENTER;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #000000;" +
            "-fx-padding: 8px 12px;"
        );
        
        // 大小列
        TableColumn<FileItem, String> sizeCol = new TableColumn<>("大小");
        sizeCol.setCellValueFactory(param -> {
            long size = param.getValue().getSize();
            String sizeText;
            if (size < 1024) {
                sizeText = size + " B";
            } else if (size < 1024 * 1024) {
                sizeText = (size / 1024) + " KB";
            } else if (size < 1024 * 1024 * 1024) {
                sizeText = (size / (1024 * 1024)) + " MB";
            } else {
                sizeText = (size / (1024 * 1024 * 1024)) + " GB";
            }
            return new SimpleStringProperty(sizeText);
        });
        sizeCol.setPrefWidth(100);
        sizeCol.setResizable(false);
        sizeCol.setStyle(
            "-fx-background-color: transparent;" +
            "-fx-border-color: transparent transparent transparent transparent;" +
            "-fx-alignment: CENTER-RIGHT;" +
            "-fx-font-size: 13px;" +
            "-fx-font-weight: bold;" +
            "-fx-text-fill: #000000;" +
            "-fx-padding: 8px 12px;"
        );
        
        // 名称列单元格工厂（无图标）
        nameCol.setCellFactory(tc -> new TableCell<FileItem, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent rgba(255, 255, 255, 0.1) transparent; -fx-padding: 8px 12px;");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent rgba(255, 255, 255, 0.1) transparent; -fx-padding: 8px 12px; -fx-text-fill: #000000;");
                }
            }
        });
        
        // 类型列单元格工厂
        typeCol.setCellFactory(tc -> new TableCell<FileItem, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent rgba(255, 255, 255, 0.1) transparent; -fx-padding: 8px 12px;");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent rgba(255, 255, 255, 0.1) transparent; -fx-padding: 8px 12px; -fx-text-fill: #000000;");
                }
            }
        });
        
        // 大小列单元格工厂
        sizeCol.setCellFactory(tc -> new TableCell<FileItem, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent transparent transparent; -fx-padding: 8px 12px;");
                } else {
                    setText(item);
                    setStyle("-fx-background-color: transparent; -fx-border-color: transparent transparent transparent transparent; -fx-padding: 8px 12px; -fx-text-fill: #000000;");
                }
            }
        });
        
        fileTable.getColumns().clear();
        Collections.addAll(fileTable.getColumns(), nameCol, typeCol, sizeCol);
        
        fileTable.setRowFactory(tv -> {
    TableRow<FileItem> row = new TableRow<>() {
        @Override
        protected void updateItem(FileItem item, boolean empty) {
            super.updateItem(item, empty);
            // 初始样式由 selected/hover 状态决定
        }
    };

    Consumer<TableRow<FileItem>> updateRowStyle = r -> {
        if (r.isEmpty()) {
            r.setStyle("-fx-background-color: transparent;");
            return;
        }

        boolean isSelected = r.isSelected();
        boolean isHovered = r.isHover();

        if (isSelected || isHovered) {
            r.setStyle("-fx-background-color: rgba(255, 255, 255, 0.2);");
        } else {
            r.setStyle("-fx-background-color: transparent;");
        }
    };

    row.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
        updateRowStyle.accept(row);
    });

    row.hoverProperty().addListener((obs, wasHovered, isHovered) -> {
        updateRowStyle.accept(row);
    });

    row.setOnMouseClicked(event -> {
        if (event.getClickCount() == 2 && !row.isEmpty()) {
            FileItem item = row.getItem();
            if (item != null) {
                if (item.isDirectory()) {
                    if (lib.fs_change_dir(item.getName()) == 0) {
                        refreshFileList();
                    } else {
                        showNotification("无法访问该目录", ACCENT);
                    }
                } else {
                    showFileEditor(item.getName());
                }
            }
        }
    });

    return row;
});
        fileTable.setFixedCellSize(35);
        VBox.setVgrow(fileTable, Priority.ALWAYS);
        container.getChildren().add(fileTable);
        
        return container;
    }
    
    private HBox createBottomBar() {
        HBox bottomBar = new HBox(10);
        bottomBar.setPadding(new Insets(15));
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setBackground(new Background(new BackgroundFill(GLASS_BACKGROUND, new CornerRadii(15), Insets.EMPTY)));
        
        Button newFileBtn = createGlassButton("新建文件");
        Button newDirBtn = createGlassButton("新建目录");
        Button deleteBtn = createGlassButton("删除");
        Button backBtn = createGlassButton("返回上级");
        
        newFileBtn.setOnAction(e -> createFile());
        newDirBtn.setOnAction(e -> createDirectory());
        deleteBtn.setOnAction(e -> deleteSelected());
        backBtn.setOnAction(e -> {
            lib.fs_change_dir("..");
            refreshFileList();
        });
        
        statusLabel = new Label("就绪");
        statusLabel.setFont(SMALL_FONT);
        statusLabel.setTextFill(DARK_TEXT);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        
        bottomBar.getChildren().addAll(newFileBtn, newDirBtn, deleteBtn, backBtn, statusLabel);
        return bottomBar;
    }
    
    private TextField createModernTextField(String placeholder) {
        TextField field = new TextField();
        field.setPromptText(placeholder);
        field.setFont(BODY_FONT);
        field.setStyle("-fx-text-fill: black; -fx-prompt-text-fill: gray;");
        field.setBackground(new Background(new BackgroundFill(Color.rgb(255, 255, 255, 0.8), new CornerRadii(8), Insets.EMPTY)));
        field.setBorder(new Border(new BorderStroke(Color.rgb(180, 180, 180, 0.5), BorderStrokeStyle.SOLID, new CornerRadii(8), BorderWidths.DEFAULT)));
        field.setPadding(new Insets(10, 15, 10, 15));
        return field;
    }
    
    private PasswordField createModernPasswordField(String placeholder) {
        PasswordField field = new PasswordField();
        field.setPromptText(placeholder);
        field.setFont(BODY_FONT);
        field.setStyle("-fx-text-fill: black; -fx-prompt-text-fill: gray;");
        field.setBackground(new Background(new BackgroundFill(Color.rgb(255, 255, 255, 0.8), new CornerRadii(8), Insets.EMPTY)));
        field.setBorder(new Border(new BorderStroke(Color.rgb(180, 180, 180, 0.5), BorderStrokeStyle.SOLID, new CornerRadii(8), BorderWidths.DEFAULT)));
        field.setPadding(new Insets(10, 15, 10, 15));
        return field;
    }
    
    private Button createGlassButton(String text) {
        Button button = new Button(text);
        button.setFont(BODY_FONT);
        button.setTextFill(DARK_TEXT);
        button.setCursor(javafx.scene.Cursor.HAND);
        button.setBackground(new Background(new BackgroundFill(BUTTON_GLASS_BACKGROUND, new CornerRadii(10), Insets.EMPTY)));
        button.setBorder(new Border(new BorderStroke(Color.rgb(180, 180, 180, 0.2), BorderStrokeStyle.SOLID, new CornerRadii(10), BorderWidths.DEFAULT)));
        button.setPadding(new Insets(10, 20, 10, 20));
        
        button.setOnMouseEntered(e -> {
            button.setBackground(new Background(new BackgroundFill(Color.rgb(160, 160, 160, 0.4), new CornerRadii(10), Insets.EMPTY)));
            button.setBorder(new Border(new BorderStroke(Color.rgb(150, 150, 150, 0.3), BorderStrokeStyle.SOLID, new CornerRadii(10), BorderWidths.DEFAULT)));
        });
        
        button.setOnMouseExited(e -> {
            button.setBackground(new Background(new BackgroundFill(BUTTON_GLASS_BACKGROUND, new CornerRadii(10), Insets.EMPTY)));
            button.setBorder(new Border(new BorderStroke(Color.rgb(180, 180, 180, 0.2), BorderStrokeStyle.SOLID, new CornerRadii(10), BorderWidths.DEFAULT)));
        });
        
        return button;
    }
    
    private void refreshFileList() {
        ObservableList<FileItem> items = FXCollections.observableArrayList();
        FileSystemLibrary.FileInfo[] files = new FileSystemLibrary.FileInfo[100];
        int count = lib.fs_list_dir(files, 100);
        
        for (int i = 0; i < count; i++) {
            String name = files[i].getName();
            String type = files[i].is_dir == 1 ? "目录" : "文件";
            long size = files[i].size;
            boolean isDir = files[i].is_dir == 1;
            items.add(new FileItem(name, type, size, isDir));
        }
        
        fileTable.setItems(items);
        pathField.setText(lib.fs_get_current_dir());
        statusLabel.setText("共 " + count + " 项");
    }
    
    private void createFile() {
        showInputDialog("新建文件", "请输入文件名:", name -> {
            if (!name.isEmpty() && lib.fs_create_file(name) == 0) {
                statusLabel.setText("创建文件: " + name);
                refreshFileList();
                showNotification("文件创建成功", SUCCESS);
            } else {
                showNotification("创建失败", ACCENT);
            }
        });
    }
    
    private void createDirectory() {
        showInputDialog("新建目录", "请输入目录名:", name -> {
            if (!name.isEmpty() && lib.fs_create_dir(name) == 0) {
                statusLabel.setText("创建目录: " + name);
                refreshFileList();
                showNotification("目录创建成功", SUCCESS);
            } else {
                showNotification("创建失败", ACCENT);
            }
        });
    }
    
    private void deleteSelected() {
        int row = fileTable.getSelectionModel().getSelectedIndex();
        if (row >= 0) {
            String name = fileTable.getItems().get(row).getName();
            String type = fileTable.getItems().get(row).getType();
            
            showConfirmDialog(
                "确认删除", 
                "确认删除 " + type + " '" + name + "'？\n" + 
                (type.equals("目录") ? "注意：目录必须为空才能删除。" : ""),
                () -> {
                    int res = lib.fs_delete_file(name);
                    if (res == 0) {
                        statusLabel.setText("已删除: " + name);
                        refreshFileList();
                        showNotification("删除成功", SUCCESS);
                    } else if (res == -2) {
                        showNotification("无法删除目录 '" + name + "'：目录不为空", ACCENT);
                    } else {
                        showNotification("删除失败", ACCENT);
                    }
                }
            );
        }
    }
    
    private void showFileEditor(String filename) {
        Stage editorStage = new Stage();
        editorStage.setTitle("编辑: " + filename);
        editorStage.setWidth(700);
        editorStage.setHeight(500);
        editorStage.initModality(Modality.APPLICATION_MODAL);
        editorStage.initOwner(primaryStage);
        
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(15));
        mainContent.setSpacing(10);
        
        byte[] buffer = new byte[4096];
        int size = lib.fs_read_file(filename, buffer, 4096);
        
        TextArea textArea = new TextArea();
        textArea.setFont(Font.font("Noto Sans Mono", 13));
        textArea.setStyle("-fx-text-fill: black;");
        if (size > 0) {
            textArea.setText(new String(buffer, 0, size));
        }
        VBox.setVgrow(textArea, Priority.ALWAYS);
        
        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(Pos.CENTER_RIGHT);
        
        Button saveBtn = createGlassButton("保存");
        Button cancelBtn = createGlassButton("取消");
        
        saveBtn.setOnAction(e -> {
            String content = textArea.getText();
            if (content == null) content = "";
            
            if (lib.fs_write_file(filename, content) >= 0) {
                statusLabel.setText("已保存: " + filename);
                refreshFileList();
                showNotification("文件保存成功", SUCCESS);
                editorStage.close();
            } else {
                showNotification("保存失败", ACCENT);
            }
        });
        
        cancelBtn.setOnAction(e -> editorStage.close());
        
        buttonBox.getChildren().addAll(saveBtn, cancelBtn);
        mainContent.getChildren().addAll(textArea, buttonBox);
        root.getChildren().add(mainContent);
        
        editorStage.setScene(new Scene(root));
        editorStage.show();
    }
    
    private void showRegisterDialog() {
        Stage registerStage = new Stage();
        registerStage.setTitle("用户注册");
        registerStage.setWidth(450);
        registerStage.setHeight(350);
        registerStage.initModality(Modality.APPLICATION_MODAL);
        registerStage.initOwner(primaryStage);
        
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(25));
        mainContent.setSpacing(15);
        mainContent.setAlignment(Pos.CENTER);
        
        TextField userField = createModernTextField("用户名");
        PasswordField passField = createModernPasswordField("密码");
        PasswordField confirmField = createModernPasswordField("确认密码");
        
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button confirmBtn = createGlassButton("确认注册");
        Button cancelBtn = createGlassButton("取消");
        
        confirmBtn.setOnAction(e -> {
            String user = userField.getText();
            String pass = passField.getText();
            String confirm = confirmField.getText();
            
            if (user.isEmpty() || pass.isEmpty()) {
                showNotification("用户名和密码不能为空", ACCENT);
                return;
            }
            
            if (!pass.equals(confirm)) {
                showNotification("两次密码输入不一致", ACCENT);
                return;
            }
            
            int result = lib.fs_register(user, pass);
            if (result == 0) {
                showNotification("注册成功！请登录", SUCCESS);
                registerStage.close();
            } else if (result == -2) {
                showNotification("用户名已存在", ACCENT);
            } else {
                showNotification("注册失败", ACCENT);
            }
        });
        
        cancelBtn.setOnAction(e -> registerStage.close());
        
        buttonBox.getChildren().addAll(confirmBtn, cancelBtn);
        mainContent.getChildren().addAll(userField, passField, confirmField, buttonBox);
        root.getChildren().add(mainContent);
        
        registerStage.setScene(new Scene(root));
        registerStage.show();
    }
    
    private void showInputDialog(String title, String headerText, Consumer<String> onConfirm) {
        Stage dialogStage = new Stage();
        dialogStage.setTitle(title);
        dialogStage.setWidth(400);
        dialogStage.setHeight(200);
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initOwner(primaryStage);
        
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(25));
        mainContent.setSpacing(20);
        mainContent.setAlignment(Pos.CENTER);
        
        Label promptLabel = new Label(headerText);
        promptLabel.setFont(BODY_FONT);
        promptLabel.setTextFill(DARK_TEXT);
        
        TextField inputField = createModernTextField("");
        
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button confirmBtn = createGlassButton("确定");
        Button cancelBtn = createGlassButton("取消");
        
        confirmBtn.setOnAction(e -> {
            String input = inputField.getText();
            if (input != null && !input.isEmpty()) {
                onConfirm.accept(input);
                dialogStage.close();
            } else {
                showNotification("输入不能为空", ACCENT);
            }
        });
        
        cancelBtn.setOnAction(e -> dialogStage.close());
        
        buttonBox.getChildren().addAll(confirmBtn, cancelBtn);
        mainContent.getChildren().addAll(promptLabel, inputField, buttonBox);
        root.getChildren().add(mainContent);
        
        dialogStage.setScene(new Scene(root));
        dialogStage.show();
    }
    
    private void showConfirmDialog(String title, String message, Runnable onConfirm) {
        Stage dialogStage = new Stage();
        dialogStage.setTitle(title);
        dialogStage.setWidth(400);
        dialogStage.setHeight(200);
        dialogStage.initModality(Modality.APPLICATION_MODAL);
        dialogStage.initOwner(primaryStage);
        
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(25));
        mainContent.setSpacing(20);
        mainContent.setAlignment(Pos.CENTER);
        
        Label messageLabel = new Label(message);
        messageLabel.setFont(BODY_FONT);
        messageLabel.setTextFill(DARK_TEXT);
        messageLabel.setWrapText(true);
        
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        
        Button confirmBtn = createGlassButton("确认");
        Button cancelBtn = createGlassButton("取消");
        
        confirmBtn.setOnAction(e -> {
            onConfirm.run();
            dialogStage.close();
        });
        
        cancelBtn.setOnAction(e -> dialogStage.close());
        
        buttonBox.getChildren().addAll(confirmBtn, cancelBtn);
        mainContent.getChildren().addAll(messageLabel, buttonBox);
        root.getChildren().add(mainContent);
        
        dialogStage.setScene(new Scene(root));
        dialogStage.show();
    }
    
    private void showNotification(String message, Color color) {
        Stage notificationStage = new Stage();
        notificationStage.setTitle("提示");
        notificationStage.setWidth(400);
        notificationStage.setHeight(150);
        notificationStage.initModality(Modality.APPLICATION_MODAL);
        notificationStage.initOwner(primaryStage);
        
        StackPane root = createLayeredPane();
        VBox mainContent = createGlassContainer();
        mainContent.setPadding(new Insets(25));
        mainContent.setSpacing(20);
        mainContent.setAlignment(Pos.CENTER);
        
        Label messageLabel = new Label(message);
        messageLabel.setFont(BODY_FONT);
        messageLabel.setTextFill(DARK_TEXT);
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(350);
        
        Button okBtn = createGlassButton("确定");
        okBtn.setPrefWidth(100);
        okBtn.setOnAction(e -> notificationStage.close());
        
        mainContent.getChildren().addAll(messageLabel, okBtn);
        root.getChildren().add(mainContent);
        
        Scene scene = new Scene(root);
        notificationStage.setScene(scene);
        
        notificationStage.setX(primaryStage.getX() + (primaryStage.getWidth() - 400) / 2);
        notificationStage.setY(primaryStage.getY() + (primaryStage.getHeight() - 150) / 2);
        
        notificationStage.show();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}
