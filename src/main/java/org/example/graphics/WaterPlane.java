package org.example.graphics;

import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.system.MemoryUtil.*;

public class WaterPlane {
    private final float size;
    private final float waterLevel;
    
    private int vaoId;
    private int vertexVboId;
    private int normalVboId;
    private int texCoordVboId;
    private int indicesVboId;
    private int vertexCount;

    public WaterPlane(float size, float waterLevel) {
        this.size = size;
        this.waterLevel = waterLevel;
        
        generateWaterPlane();
    }

    private void generateWaterPlane() {
        // Tạo một mặt phẳng lớn cho nước
        int gridSize = 20; // Chia mặt phẳng nước thành lưới nhỏ để có thể tạo hiệu ứng sóng sau này
        float cellSize = size / gridSize;
        
        int totalVertices = (gridSize + 1) * (gridSize + 1);
        float[] vertices = new float[totalVertices * 3];
        float[] normals = new float[totalVertices * 3];
        float[] texCoords = new float[totalVertices * 2];
        
        int vertexPointer = 0;
        int normalPointer = 0;
        int texPointer = 0;
        
        // Tạo vertices cho mặt phẳng nước
        for (int z = 0; z <= gridSize; z++) {
            for (int x = 0; x <= gridSize; x++) {
                // Vị trí vertex
                vertices[vertexPointer++] = x * cellSize;
                vertices[vertexPointer++] = waterLevel; // Độ cao cố định của mặt nước
                vertices[vertexPointer++] = z * cellSize;
                
                // Normal vector (hướng lên trên)
                normals[normalPointer++] = 0.0f;
                normals[normalPointer++] = 1.0f;
                normals[normalPointer++] = 0.0f;
                
                // Texture coordinates
                texCoords[texPointer++] = (float) x / gridSize;
                texCoords[texPointer++] = (float) z / gridSize;
            }
        }
        
        // Tạo indices
        int indicesCount = gridSize * gridSize * 6;
        int[] indices = new int[indicesCount];
        int indicePointer = 0;
        
        for (int z = 0; z < gridSize; z++) {
            for (int x = 0; x < gridSize; x++) {
                int topLeft = z * (gridSize + 1) + x;
                int topRight = topLeft + 1;
                int bottomLeft = (z + 1) * (gridSize + 1) + x;
                int bottomRight = bottomLeft + 1;
                
                // Tam giác 1
                indices[indicePointer++] = topLeft;
                indices[indicePointer++] = bottomLeft;
                indices[indicePointer++] = topRight;
                
                // Tam giác 2
                indices[indicePointer++] = topRight;
                indices[indicePointer++] = bottomLeft;
                indices[indicePointer++] = bottomRight;
            }
        }
        
        vertexCount = indicesCount;
        
        // Upload dữ liệu lên GPU
        uploadToGPU(vertices, normals, texCoords, indices);
    }

    private void uploadToGPU(float[] vertices, float[] normals, float[] texCoords, int[] indices) {
        // Tạo VAO
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);
        
        // Upload vertices
        FloatBuffer vertexBuffer = memAllocFloat(vertices.length);
        vertexBuffer.put(vertices).flip();
        
        vertexVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vertexVboId);
        glBufferData(GL_ARRAY_BUFFER, vertexBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(0);
        
        memFree(vertexBuffer);
        
        // Upload normals
        FloatBuffer normalBuffer = memAllocFloat(normals.length);
        normalBuffer.put(normals).flip();
        
        normalVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, normalVboId);
        glBufferData(GL_ARRAY_BUFFER, normalBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(1);
        
        memFree(normalBuffer);
        
        // Upload texture coordinates
        FloatBuffer texCoordBuffer = memAllocFloat(texCoords.length);
        texCoordBuffer.put(texCoords).flip();
        
        texCoordVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, texCoordVboId);
        glBufferData(GL_ARRAY_BUFFER, texCoordBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(2, 2, GL_FLOAT, false, 0, 0);
        glEnableVertexAttribArray(2);
        
        memFree(texCoordBuffer);
        
        // Upload indices
        IntBuffer indicesBuffer = memAllocInt(indices.length);
        indicesBuffer.put(indices).flip();
        
        indicesVboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, indicesVboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_STATIC_DRAW);
        
        memFree(indicesBuffer);
        
        // Unbind
        glBindVertexArray(0);
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    public void render() {
        glBindVertexArray(vaoId);
        glDrawElements(GL_TRIANGLES, vertexCount, GL_UNSIGNED_INT, 0);
        glBindVertexArray(0);
    }

    public void cleanup() {
        glDeleteVertexArrays(vaoId);
        glDeleteBuffers(vertexVboId);
        glDeleteBuffers(normalVboId);
        glDeleteBuffers(texCoordVboId);
        glDeleteBuffers(indicesVboId);
    }
    
    public float getWaterLevel() {
        return waterLevel;
    }
}
