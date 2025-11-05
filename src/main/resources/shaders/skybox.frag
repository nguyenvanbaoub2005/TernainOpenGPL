#version 330 core

// Input từ vertex shader
in vec3 TexCoords;

// Output màu
out vec4 FragColor;

// Cubemap texture
uniform samplerCube skybox;
uniform float time; // Thời gian để tạo chuyển động mây

// Hàm noise đơn giản (pseudo-random)
float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

// Perlin-like noise 2D
float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f); // Smoothstep
    
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

// Fractal Brownian Motion (FBM) - nhiều lớp noise
float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    float frequency = 1.0;
    
    for (int i = 0; i < 5; i++) {
        value += amplitude * noise(p * frequency);
        frequency *= 2.0;
        amplitude *= 0.5;
    }
    
    return value;
}

// Tạo mây
float cloudPattern(vec2 uv, float time) {
    // Di chuyển mây theo thời gian
    uv += vec2(time * 0.02, time * 0.01); // Tốc độ di chuyển
    
    // Tạo pattern mây với nhiều lớp
    float clouds = fbm(uv * 2.0);
    
    // Thêm chi tiết nhỏ
    clouds += fbm(uv * 5.0 + time * 0.03) * 0.5;
    
    // Thêm biến dạng (warping) để mây trông tự nhiên hơn
    vec2 warp = vec2(fbm(uv * 1.0 + time * 0.02), 
                     fbm(uv * 1.0 + time * 0.02 + 100.0));
    clouds += fbm(uv * 3.0 + warp * 0.5) * 0.3;
    
    return clouds;
}

void main()
{    
    // Lấy màu trời gốc từ cubemap
    vec4 skyColor = texture(skybox, TexCoords);
    
    // Chỉ vẽ mây ở phần trên của bầu trời (y > 0)
    if (TexCoords.y > 0.0) {
        // Chuyển đổi tọa độ 3D sang 2D UV cho mây
        vec2 cloudUV = TexCoords.xz / (TexCoords.y + 0.5); // Projection
        
        // Tạo pattern mây
        float cloudDensity = cloudPattern(cloudUV * 0.5, time);
        
        // Điều chỉnh ngưỡng để tạo hình dạng mây
        cloudDensity = smoothstep(0.4, 0.7, cloudDensity);
        
        // Màu mây (trắng với chút xám)
        vec3 cloudColor = vec3(0.95, 0.95, 0.98);
        
        // Tạo bóng cho mây (mây dày hơn thì tối hơn)
        float cloudShading = mix(0.7, 1.0, cloudDensity);
        cloudColor *= cloudShading;
        
        // Thêm hiệu ứng mây mỏng ở viền (alpha)
        float cloudAlpha = cloudDensity * 0.85;
        
        // Fade out mây khi gần chân trời
        float horizonFade = smoothstep(0.0, 0.3, TexCoords.y);
        cloudAlpha *= horizonFade;
        
        // Mix màu trời với màu mây
        skyColor.rgb = mix(skyColor.rgb, cloudColor, cloudAlpha);
    }
    
    FragColor = skyColor;
}
