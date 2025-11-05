#version 330 core

// Input từ vertex shader
in vec3 FragPos;
in vec3 Normal;
in vec2 TexCoord;

// Output
out vec4 FragColor;

// Uniforms
uniform vec3 lightPos;
uniform vec3 viewPos;
uniform vec3 lightColor;
uniform vec3 fogColor;
uniform float fogDensity;
uniform float fogGradient;
uniform float time;

void main() {
    // Màu nước với độ trong suốt
    vec3 deepWaterColor = vec3(0.0, 0.2, 0.4);    // Nước sâu màu xanh đậm
    vec3 shallowWaterColor = vec3(0.0, 0.4, 0.6);  // Nước nông màu xanh nhạt hơn
    
    // Trộn màu dựa trên góc nhìn (Fresnel effect)
    vec3 norm = normalize(Normal);
    vec3 viewDir = normalize(viewPos - FragPos);
    float fresnel = pow(1.0 - max(dot(viewDir, norm), 0.0), 3.0);
    
    vec3 waterColor = mix(deepWaterColor, shallowWaterColor, fresnel);
    
    // Ánh sáng môi trường
    float ambientStrength = 0.5;
    vec3 ambient = ambientStrength * lightColor;
    
    // Ánh sáng khuếch tán
    vec3 lightDir = normalize(lightPos - FragPos);
    float diff = max(dot(norm, lightDir), 0.0);
    vec3 diffuse = diff * lightColor * 0.4;
    
    // Ánh sáng phản chiếu (nước có phản chiếu mạnh)
    vec3 reflectDir = reflect(-lightDir, norm);
    float spec = pow(max(dot(viewDir, reflectDir), 0.0), 128.0);
    vec3 specular = 1.2 * spec * lightColor;
    
    // Tổng hợp ánh sáng
    vec3 result = (ambient + diffuse + specular) * waterColor;
    
    // Áp dụng sương mù
    float distance = length(viewPos - FragPos);
    float fogAmount = 1.0 - exp(-pow(distance * fogDensity, fogGradient));
    fogAmount = clamp(fogAmount, 0.0, 1.0);
    result = mix(result, fogColor, fogAmount);
    
    // Độ trong suốt của nước (alpha)
    float alpha = 0.7 + fresnel * 0.3; // Nước hơi trong suốt
    
    FragColor = vec4(result, alpha);
}
