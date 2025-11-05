package org.example.terrain;

import org.joml.Vector3f;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.opengl.GL20.*;
import static org.lwjgl.opengl.GL30.*;
import static org.lwjgl.system.MemoryUtil.*;

public class Terrain {
    private final int gridSize;
    private final float scale;
    private final float heightScale;
    
    private int vaoId;
    private int vertexVboId;
    private int normalVboId;
    private int texCoordVboId;
    private int indicesVboId;
    private int vertexCount;
    
    private float[][] heights;

    public Terrain(int gridSize, float scale, float heightScale, PerlinNoise noise) {
        this.gridSize = gridSize;
        this.scale = scale;
        this.heightScale = heightScale;
        
        generateTerrain(noise);
    }

    private void generateTerrain(PerlinNoise noise) {
        // Sinh độ cao sử dụng Perlin Noise với các đặc điểm địa hình đa dạng
        heights = new float[gridSize][gridSize];
        
        for (int z = 0; z < gridSize; z++) {
            for (int x = 0; x < gridSize; x++) {
                double nx = (double) x / gridSize;
                double nz = (double) z / gridSize;
                
                // 1. Địa hình cơ bản với fractal noise
                double baseHeight = noise.fractalNoise(nx * 4, nz * 4, 6, 0.5);
                
                // 2. Tạo núi cao (Mountains) - sử dụng noise tần số cao
                double mountainNoise = noise.fractalNoise(nx * 8, nz * 8, 4, 0.6);
                double mountainMask = Math.max(0, mountainNoise * 1.5 - 0.3); // Chỉ giữ vùng cao
                mountainMask = Math.pow(mountainMask, 2.5); // Làm sắc nét đỉnh núi
                double mountains = mountainMask * 1.8; // Núi cao gấp 1.8 lần
                
                // 3. Tạo cao nguyên (Plateau) - vùng cao nhưng phẳng
                double plateauNoise = noise.noise(nx * 2, nz * 2);
                double plateauMask = (plateauNoise > 0.2 && plateauNoise < 0.6) ? 1.0 : 0.0;
                double plateau = plateauMask * 0.5; // Cao nguyên ở độ cao trung bình
                
                // 4. Tạo đồi (Hills) - địa hình gợn sóng nhẹ
                double hillsNoise = noise.fractalNoise(nx * 6, nz * 6, 3, 0.5);
                double hills = hillsNoise * 0.3;
                
                // 4.5. Tạo ngọn núi cao tự nhiên (Natural Mountain Peak)
                // Vị trí ngọn núi: khoảng 65% theo cả hai trục
                double peakCenterX = 0.65;
                double peakCenterZ = 0.65;
                double distToPeak = Math.sqrt(Math.pow(nx - peakCenterX, 2) + Math.pow(nz - peakCenterZ, 2));
                
                double peak = 0.0;
                double peakRadius = 0.15; // Bán kính ảnh hưởng của núi (tăng để rộng hơn)
                
                if (distToPeak < peakRadius) {
                    // Tạo base shape cho núi (không hoàn hảo)
                    double baseShape = 1.0 - (distToPeak / peakRadius);
                    
                    // Sử dụng nhiều lớp noise khác nhau để tạo hình dạng phức tạp
                    
                    // 1. Large scale features (hình dạng tổng thể)
                    double largeNoise = noise.fractalNoise(nx * 8, nz * 8, 3, 0.55);
                    largeNoise = (largeNoise + 1.0) / 2.0; // Normalize về 0-1
                    
                    // 2. Medium scale features (các ridge và valley)
                    double mediumNoise = noise.fractalNoise(nx * 15, nz * 15, 4, 0.5);
                    
                    // 3. Small scale features (đá, khe nứt)
                    double smallNoise = noise.fractalNoise(nx * 35, nz * 35, 3, 0.6);
                    
                    // Tạo ridges (các rặng núi nhỏ) bằng cách lấy abs của noise
                    double ridgeNoise = Math.abs(noise.fractalNoise(nx * 12 + 50, nz * 12 + 50, 4, 0.5));
                    ridgeNoise = 1.0 - ridgeNoise; // Đảo ngược để ridge là phần cao
                    ridgeNoise = Math.pow(ridgeNoise, 2.0); // Làm sắc nét ridge
                    
                    // Kết hợp các yếu tố với trọng số khác nhau
                    double mountainShape = baseShape * largeNoise; // Base shape bị biến dạng bởi noise
                    mountainShape = Math.pow(mountainShape, 1.8); // Làm cho sườn núi dốc hơn
                    
                    // Thêm ridges (mạnh hơn ở phần giữa núi)
                    mountainShape += ridgeNoise * 0.4 * baseShape;
                    
                    // Thêm medium noise để tạo gồ ghề
                    mountainShape += mediumNoise * 0.15 * baseShape;
                    
                    // Thêm small noise cho chi tiết nhỏ (mạnh hơn ở gần đỉnh)
                    mountainShape += smallNoise * 0.08 * mountainShape;
                    
                    // Tạo một số đỉnh phụ xung quanh
                    double subPeakNoise = noise.fractalNoise(nx * 10 + 100, nz * 10 + 100, 2, 0.6);
                    if (subPeakNoise > 0.3 && distToPeak > 0.03 && distToPeak < 0.12) {
                        mountainShape += (subPeakNoise - 0.3) * 0.3;
                    }
                    
                    // Tạo erosion effect (vết xói mòn) - giảm độ cao ở một số vùng
                    double erosionNoise = noise.fractalNoise(nx * 18 + 200, nz * 18 + 200, 3, 0.5);
                    if (erosionNoise < -0.2) {
                        mountainShape *= (1.0 + erosionNoise * 0.3); // Giảm độ cao
                    }
                    
                    peak = mountainShape * 1.9; // Độ cao tổng thể của núi
                    
                    // Đảm bảo đỉnh núi không quá nhọn
                    if (distToPeak < 0.02) {
                        double smoothFactor = distToPeak / 0.02;
                        peak *= (0.8 + 0.2 * smoothFactor); // Làm phẳng đỉnh một chút
                    }
                }
                
                // 5. Tạo hồ (Lakes) - vùng trũng tròn
                double lakeNoise = noise.noise(nx * 3 + 100, nz * 3 + 100);
                double lakeMask = Math.max(0, -lakeNoise * 1.5 - 0.2);
                lakeMask = Math.pow(lakeMask, 2.0);
                double lake = -lakeMask * 0.6; // Hồ là vùng trũng
                
                // 6. Tạo sông (River) - vùng thấp chảy theo đường cong
                double riverNoise1 = noise.noise(nx * 10, nz * 2);
                // Tạo đường sông hẹp bằng cách kiểm tra khoảng cách đến đường trung tâm
                double riverDist = Math.abs(Math.sin(nx * Math.PI * 2 + riverNoise1 * 0.5) - nz + 0.3);
                double riverMask = riverDist < 0.08 ? 1.0 : 0.0; // Sông rộng khoảng 8% kích thước
                double river = -riverMask * 0.7; // Sông là vùng thấp
                
                // 7. Tạo biển (Ocean) - vùng thấp ở rìa
                double distToEdge = Math.min(Math.min(nx, 1 - nx), Math.min(nz, 1 - nz));
                double oceanMask = distToEdge < 0.15 ? (1.0 - distToEdge / 0.15) : 0.0;
                double ocean = -oceanMask * 1.2; // Biển rất thấp
                
                // Kết hợp tất cả các yếu tố
                double finalHeight = baseHeight * 0.4 + mountains + plateau + hills + peak + lake + river + ocean;
                
                // Đảm bảo sông không cao hơn địa hình xung quanh
                if (riverMask > 0) {
                    finalHeight = Math.min(finalHeight, -0.3);
                }
                
                // Đảm bảo hồ không cao hơn mực nước
                if (lakeMask > 0.5) {
                    finalHeight = Math.min(finalHeight, -0.1);
                }
                
                heights[z][x] = (float) finalHeight * heightScale;
            }
        }
        
        // Làm mượt địa hình có chọn lọc (chỉ cho sông, hồ, đồng bằng - không làm mượt núi)
        smoothTerrainSelective();
        
        // Tạo dữ liệu mesh
        int verticesPerRow = gridSize;
        int totalVertices = verticesPerRow * verticesPerRow;
        
        float[] vertices = new float[totalVertices * 3];   // x, y, z
        float[] normals = new float[totalVertices * 3];    // nx, ny, nz
        float[] texCoords = new float[totalVertices * 2];  // u, v
        
        int vertexPointer = 0;
        int normalPointer = 0;
        int texPointer = 0;
        
        for (int z = 0; z < gridSize; z++) {
            for (int x = 0; x < gridSize; x++) {
                // Vị trí vertex
                vertices[vertexPointer++] = x * scale;
                vertices[vertexPointer++] = heights[z][x];
                vertices[vertexPointer++] = z * scale;
                
                // Tọa độ texture (UV mapping)
                texCoords[texPointer++] = (float) x / (gridSize - 1);
                texCoords[texPointer++] = (float) z / (gridSize - 1);
                
                // Normal vector (sẽ được tính sau)
                normalPointer += 3;
            }
        }
        
        // Tính normal vectors cho ánh sáng
        calculateNormals(normals, vertices);
        
        // Tạo indices cho tam giác (mỗi ô vuông = 2 tam giác)
        int indicesCount = (gridSize - 1) * (gridSize - 1) * 6;
        int[] indices = new int[indicesCount];
        int indicePointer = 0;
        
        for (int z = 0; z < gridSize - 1; z++) {
            for (int x = 0; x < gridSize - 1; x++) {
                int topLeft = z * gridSize + x;
                int topRight = topLeft + 1;
                int bottomLeft = (z + 1) * gridSize + x;
                int bottomRight = bottomLeft + 1;
                
                // Tam giác 1 (trên trái)
                indices[indicePointer++] = topLeft;
                indices[indicePointer++] = bottomLeft;
                indices[indicePointer++] = topRight;
                
                // Tam giác 2 (dưới phải)
                indices[indicePointer++] = topRight;
                indices[indicePointer++] = bottomLeft;
                indices[indicePointer++] = bottomRight;
            }
        }
        
        vertexCount = indicesCount;
        
        // Upload dữ liệu lên GPU
        uploadToGPU(vertices, normals, texCoords, indices);
    }
    
    private void smoothTerrainSelective() {
        // Làm mượt có chọn lọc - chỉ làm mượt vùng thấp (sông, hồ, đồng bằng)
        // Không làm mượt núi (height > 15.0) để giữ chi tiết
        float[][] smoothed = new float[gridSize][gridSize];
        
        for (int z = 0; z < gridSize; z++) {
            for (int x = 0; x < gridSize; x++) {
                float currentHeight = heights[z][x];
                
                // Chỉ làm mượt vùng thấp và trung bình
                if (currentHeight < 15.0f) {
                    float sum = currentHeight;
                    int count = 1;
                    
                    // Lấy trung bình với 4 ô xung quanh
                    if (x > 0) { sum += heights[z][x - 1]; count++; }
                    if (x < gridSize - 1) { sum += heights[z][x + 1]; count++; }
                    if (z > 0) { sum += heights[z - 1][x]; count++; }
                    if (z < gridSize - 1) { sum += heights[z + 1][x]; count++; }
                    
                    smoothed[z][x] = sum / count;
                } else {
                    // Giữ nguyên độ cao cho vùng núi
                    smoothed[z][x] = currentHeight;
                }
            }
        }
        
        heights = smoothed;
    }

    private void calculateNormals(float[] normals, float[] vertices) {
        // Tính normal vectors sử dụng tích có hướng (cross product) của các cạnh tam giác
        for (int z = 0; z < gridSize; z++) {
            for (int x = 0; x < gridSize; x++) {
                Vector3f normal = new Vector3f(0, 0, 0);
                
                // Lấy vị trí vertex hiện tại
                int index = (z * gridSize + x) * 3;
                Vector3f v0 = new Vector3f(vertices[index], vertices[index + 1], vertices[index + 2]);
                
                // Tính normal từ các tam giác xung quanh
                if (x > 0 && z > 0) {
                    int leftIndex = (z * gridSize + (x - 1)) * 3;
                    int topIndex = ((z - 1) * gridSize + x) * 3;
                    
                    Vector3f v1 = new Vector3f(vertices[leftIndex], vertices[leftIndex + 1], vertices[leftIndex + 2]);
                    Vector3f v2 = new Vector3f(vertices[topIndex], vertices[topIndex + 1], vertices[topIndex + 2]);
                    
                    Vector3f edge1 = new Vector3f(v1).sub(v0);
                    Vector3f edge2 = new Vector3f(v2).sub(v0);
                    Vector3f cross = new Vector3f(edge1).cross(edge2);
                    normal.add(cross);
                }
                
                if (x < gridSize - 1 && z < gridSize - 1) {
                    int rightIndex = (z * gridSize + (x + 1)) * 3;
                    int bottomIndex = ((z + 1) * gridSize + x) * 3;
                    
                    Vector3f v1 = new Vector3f(vertices[rightIndex], vertices[rightIndex + 1], vertices[rightIndex + 2]);
                    Vector3f v2 = new Vector3f(vertices[bottomIndex], vertices[bottomIndex + 1], vertices[bottomIndex + 2]);
                    
                    Vector3f edge1 = new Vector3f(v1).sub(v0);
                    Vector3f edge2 = new Vector3f(v2).sub(v0);
                    Vector3f cross = new Vector3f(edge1).cross(edge2);
                    normal.add(cross);
                }
                
                // Chuẩn hóa vector
                normal.normalize();
                
                normals[index] = normal.x;
                normals[index + 1] = normal.y;
                normals[index + 2] = normal.z;
            }
        }
    }

    private void uploadToGPU(float[] vertices, float[] normals, float[] texCoords, int[] indices) {
        // Tạo VAO (Vertex Array Object)
        vaoId = glGenVertexArrays();
        glBindVertexArray(vaoId);
        
        // Upload vertices (vị trí đỉnh)
        FloatBuffer verticesBuffer = memAllocFloat(vertices.length);
        verticesBuffer.put(vertices).flip();
        vertexVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vertexVboId);
        glBufferData(GL_ARRAY_BUFFER, verticesBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(0, 3, GL_FLOAT, false, 0, 0);
        memFree(verticesBuffer);
        
        // Upload normals (vector pháp tuyến)
        FloatBuffer normalsBuffer = memAllocFloat(normals.length);
        normalsBuffer.put(normals).flip();
        normalVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, normalVboId);
        glBufferData(GL_ARRAY_BUFFER, normalsBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(1, 3, GL_FLOAT, false, 0, 0);
        memFree(normalsBuffer);
        
        // Upload texture coordinates (tọa độ UV)
        FloatBuffer texCoordsBuffer = memAllocFloat(texCoords.length);
        texCoordsBuffer.put(texCoords).flip();
        texCoordVboId = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, texCoordVboId);
        glBufferData(GL_ARRAY_BUFFER, texCoordsBuffer, GL_STATIC_DRAW);
        glVertexAttribPointer(2, 2, GL_FLOAT, false, 0, 0);
        memFree(texCoordsBuffer);
        
        // Upload indices (chỉ số đỉnh)
        IntBuffer indicesBuffer = memAllocInt(indices.length);
        indicesBuffer.put(indices).flip();
        indicesVboId = glGenBuffers();
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, indicesVboId);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indicesBuffer, GL_STATIC_DRAW);
        memFree(indicesBuffer);
        
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glBindVertexArray(0);
    }

    public void render() {
        glBindVertexArray(vaoId);
        glEnableVertexAttribArray(0);
        glEnableVertexAttribArray(1);
        glEnableVertexAttribArray(2);
        
        glDrawElements(GL_TRIANGLES, vertexCount, GL_UNSIGNED_INT, 0);
        
        glDisableVertexAttribArray(0);
        glDisableVertexAttribArray(1);
        glDisableVertexAttribArray(2);
        glBindVertexArray(0);
    }

    public void cleanup() {
        glDisableVertexAttribArray(0);
        
        glBindBuffer(GL_ARRAY_BUFFER, 0);
        glDeleteBuffers(vertexVboId);
        glDeleteBuffers(normalVboId);
        glDeleteBuffers(texCoordVboId);
        glDeleteBuffers(indicesVboId);
        
        glBindVertexArray(0);
        glDeleteVertexArrays(vaoId);
    }

    public float getHeightAt(float x, float z) {
        // Lấy độ cao tại vị trí (x, z)
        int gridX = (int) (x / scale);
        int gridZ = (int) (z / scale);
        
        if (gridX < 0 || gridX >= gridSize - 1 || gridZ < 0 || gridZ >= gridSize - 1) {
            return 0;
        }
        
        return heights[gridZ][gridX];
    }

    public int getGridSize() {
        return gridSize;
    }

    public float getScale() {
        return scale;
    }
}
