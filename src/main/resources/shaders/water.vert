#version 330 core

// Input
layout(location = 0) in vec3 position;
layout(location = 1) in vec3 normal;
layout(location = 2) in vec2 texCoord;

// Output đến fragment shader
out vec3 FragPos;
out vec3 Normal;
out vec2 TexCoord;

// Uniforms
uniform mat4 model;
uniform mat4 view;
uniform mat4 projection;
uniform float time; // Thời gian để tạo hiệu ứng sóng

void main() {
    // Tạo sóng nước đơn giản
    vec3 pos = position;
    float wave1 = sin(pos.x * 0.5 + time * 2.0) * 0.15;
    float wave2 = cos(pos.z * 0.4 + time * 1.5) * 0.1;
    pos.y += wave1 + wave2;
    
    FragPos = vec3(model * vec4(pos, 1.0));
    Normal = mat3(transpose(inverse(model))) * normal;
    TexCoord = texCoord;
    
    gl_Position = projection * view * vec4(FragPos, 1.0);
}
