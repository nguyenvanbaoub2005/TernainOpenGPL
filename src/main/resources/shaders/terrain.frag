#version 330 core

// Input từ vertex shader
in vec3 FragPos;   // Vị trí fragment
in vec3 Normal;    // Vector pháp tuyến
in vec2 TexCoord;  // Tọa độ texture
in float Height;   // Độ cao

// Output màu cuối cùng
out vec4 FragColor;

// Uniforms
uniform vec3 lightPos;    // Vị trí nguồn sáng
uniform vec3 viewPos;     // Vị trí camera
uniform vec3 lightColor;  // Màu ánh sáng

// Fog uniforms
uniform vec3 fogColor;    // Màu sương mù
uniform float fogDensity; // Độ dày sương mù
uniform float fogGradient; // Gradient của sương mù

// Texture samplers
uniform sampler2D grassTexture;  // Texture cỏ
uniform sampler2D rockTexture;   // Texture đá
uniform sampler2D snowTexture;   // Texture tuyết

// Hàm tính ánh sáng Blinn-Phong
vec3 calculateLighting(vec3 color) {
    // 1. Ambient (ánh sáng môi trường)
    float ambientStrength = 0.3;
    vec3 ambient = ambientStrength * lightColor;
    
    // 2. Diffuse (ánh sáng khuếch tán)
    vec3 norm = normalize(Normal);
    vec3 lightDir = normalize(lightPos - FragPos);
    float diff = max(dot(norm, lightDir), 0.0);
    vec3 diffuse = diff * lightColor;
    
    // 3. Specular (ánh sáng phản chiếu - Blinn-Phong)
    float specularStrength = 0.2;
    vec3 viewDir = normalize(viewPos - FragPos);
    vec3 halfwayDir = normalize(lightDir + viewDir);
    float spec = pow(max(dot(norm, halfwayDir), 0.0), 32.0);
    vec3 specular = specularStrength * spec * lightColor;
    
    // Tổng hợp ánh sáng
    return (ambient + diffuse + specular) * color;
}

void main() {
    // Lấy màu texture
    vec4 grassColor = texture(grassTexture, TexCoord * 10.0);
    vec4 rockColor = texture(rockTexture, TexCoord * 10.0);
    vec4 snowColor = texture(snowTexture, TexCoord * 10.0);
    
    vec4 finalColor;
    
    // Màu cho các địa hình đặc biệt
    vec4 oceanColor = vec4(0.1, 0.3, 0.6, 1.0);   // Màu nước biển đậm
    vec4 waterColor = vec4(0.2, 0.5, 0.7, 1.0);   // Màu nước sông/hồ
    vec4 sandColor = vec4(0.9, 0.85, 0.6, 1.0);   // Màu cát bờ biển
    
    // Phân loại địa hình theo độ cao
    if (Height < -15.0) {
        // Biển sâu (Deep Ocean)
        finalColor = oceanColor;
    } else if (Height < -5.0) {
        // Biển nông (Shallow Ocean) - chuyển từ biển sâu sang bờ biển
        float blend = (Height + 15.0) / 10.0;
        finalColor = mix(oceanColor, waterColor, blend);
    } else if (Height < 0.0) {
        // Sông, Hồ hoặc bờ biển (Water/Beach transition)
        float blend = (Height + 5.0) / 5.0;
        finalColor = mix(waterColor, sandColor, blend);
    } else if (Height < 3.0) {
        // Bãi cát/Bờ (Sand/Beach)
        float blend = Height / 3.0;
        finalColor = mix(sandColor, grassColor, blend);
    } else if (Height < 8.0) {
        // Đồng bằng: Cỏ xanh
        finalColor = grassColor;
    } else if (Height < 18.0) {
        // Đồi và Cao nguyên: Cỏ -> Đá (chuyển tiếp mượt)
        float blend = (Height - 8.0) / 10.0;
        finalColor = mix(grassColor, rockColor, blend);
    } else if (Height < 30.0) {
        // Núi: Đá -> Tuyết (chuyển tiếp mượt)
        float blend = (Height - 18.0) / 12.0;
        finalColor = mix(rockColor, snowColor, blend);
    } else if (Height < 50.0) {
        // Núi cao: Tuyết với chút đá
        float blend = (Height - 30.0) / 20.0;
        finalColor = mix(snowColor, vec4(0.95, 0.95, 0.98, 1.0), blend);
    } else {
        // Đỉnh núi rất cao: Tuyết trắng tinh khiết
        finalColor = vec4(0.98, 0.98, 1.0, 1.0);
    }
    
    // Blend thêm dựa theo độ dốc (vùng dốc = đá)
    float slope = 1.0 - abs(normalize(Normal).y);
    if (slope > 0.5 && Height > 3.0) {
        float rockBlend = (slope - 0.5) / 0.5;
        finalColor = mix(finalColor, rockColor, rockBlend * 0.7);
    }
    
    // Áp dụng ánh sáng (giảm ánh sáng cho nước)
    vec3 result;
    if (Height < 0.0) {
        // Nước có phản chiếu mạnh hơn
        vec3 norm = normalize(Normal);
        vec3 lightDir = normalize(lightPos - FragPos);
        vec3 viewDir = normalize(viewPos - FragPos);
        vec3 reflectDir = reflect(-lightDir, norm);
        
        float ambientStrength = 0.4;
        vec3 ambient = ambientStrength * lightColor;
        
        float diff = max(dot(norm, lightDir), 0.0);
        vec3 diffuse = diff * lightColor * 0.6;
        
        float spec = pow(max(dot(viewDir, reflectDir), 0.0), 64.0);
        vec3 specular = 0.8 * spec * lightColor;
        
        result = (ambient + diffuse + specular) * finalColor.rgb;
    } else {
        result = calculateLighting(finalColor.rgb);
    }
    
    // Tính sương mù dựa theo khoảng cách
    float distance = length(viewPos - FragPos);
    float fogAmount = 1.0 - exp(-pow(distance * fogDensity, fogGradient));
    fogAmount = clamp(fogAmount, 0.0, 1.0);
    
    // Trộn màu với sương mù
    result = mix(result, fogColor, fogAmount);
    
    FragColor = vec4(result, 1.0);
}
