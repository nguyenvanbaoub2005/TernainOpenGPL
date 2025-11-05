package org.example.engine;

import org.joml.Vector2d;
import org.joml.Vector2f;

import static org.lwjgl.glfw.GLFW.*;

public class InputHandler {
    private final Vector2f displayVector;
    private final Vector2d previousPos;
    private final Vector2d currentPos;
    private boolean inWindow;
    private boolean leftButtonPressed;
    private boolean rightButtonPressed;
    private boolean firstMouse;
    
    private float scrollOffset = 0.0f; // Giá trị scroll từ callback
    private boolean altPressed = false; // Trạng thái phím Alt

    public InputHandler() {
        previousPos = new Vector2d(-1, -1);
        currentPos = new Vector2d(0, 0);
        displayVector = new Vector2f();
        inWindow = false;
        leftButtonPressed = false;
        rightButtonPressed = false;
        firstMouse = true;
    }

    public void init(Window window) {
        long windowHandle = window.getWindowHandle();
        
        // Callback cho vị trí chuột
        glfwSetCursorPosCallback(windowHandle, (handle, xpos, ypos) -> {
            currentPos.x = xpos;
            currentPos.y = ypos;
        });

        // Callback cho nút chuột
        glfwSetMouseButtonCallback(windowHandle, (handle, button, action, mods) -> {
            leftButtonPressed = button == GLFW_MOUSE_BUTTON_1 && action == GLFW_PRESS;
            rightButtonPressed = button == GLFW_MOUSE_BUTTON_2 && action == GLFW_PRESS;
        });

        // Callback khi chuột vào/ra cửa sổ
        glfwSetCursorEnterCallback(windowHandle, (handle, entered) -> {
            inWindow = entered;
        });
        
        // Callback cho scroll (zoom)
        glfwSetScrollCallback(windowHandle, (handle, xoffset, yoffset) -> {
            scrollOffset = (float) yoffset;
        });

        // Bắt con trỏ chuột (FPS mode)
        glfwSetInputMode(windowHandle, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
    }

    public void update(Window window) {
        displayVector.x = 0;
        displayVector.y = 0;
        
        // Kiểm tra trạng thái phím Alt
        boolean altCurrentlyPressed = isKeyPressed(window, GLFW_KEY_LEFT_ALT) || isKeyPressed(window, GLFW_KEY_RIGHT_ALT);
        
        // Khi trạng thái Alt thay đổi, cập nhật chế độ con trỏ
        if (altCurrentlyPressed != altPressed) {
            altPressed = altCurrentlyPressed;
            long windowHandle = window.getWindowHandle();
            
            if (altPressed) {
                // Hiển thị con trỏ chuột khi nhấn Alt
                glfwSetInputMode(windowHandle, GLFW_CURSOR, GLFW_CURSOR_NORMAL);
            } else {
                // Ẩn con trỏ chuột khi thả Alt
                glfwSetInputMode(windowHandle, GLFW_CURSOR, GLFW_CURSOR_DISABLED);
                // Reset vị trí chuột để tránh giật khi quay lại chế độ FPS
                firstMouse = true;
            }
        }
        
        if (firstMouse) {
            previousPos.x = currentPos.x;
            previousPos.y = currentPos.y;
            firstMouse = false;
        }

        // Chỉ cập nhật display vector khi không giữ Alt
        if (!altPressed && previousPos.x > 0 && previousPos.y > 0 && inWindow) {
            double deltax = currentPos.x - previousPos.x;
            double deltay = currentPos.y - previousPos.y;
            
            boolean rotateX = deltax != 0;
            boolean rotateY = deltay != 0;
            
            if (rotateX) {
                displayVector.y = (float) deltax;
            }
            if (rotateY) {
                displayVector.x = (float) deltay;
            }
        }
        
        previousPos.x = currentPos.x;
        previousPos.y = currentPos.y;
    }

    public Vector2f getDisplayVector() {
        return displayVector;
    }

    public boolean isKeyPressed(Window window, int keyCode) {
        return glfwGetKey(window.getWindowHandle(), keyCode) == GLFW_PRESS;
    }
    
    public float getScrollOffset() {
        float offset = scrollOffset;
        scrollOffset = 0.0f; // Reset sau khi đọc
        return offset;
    }
    
    public boolean isAltPressed() {
        return altPressed;
    }
}
