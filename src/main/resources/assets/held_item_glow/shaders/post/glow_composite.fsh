#version 330

// Held Item Glow - screen-blends a soft, slightly whitened bloom of the held item over the frame.
uniform sampler2D MainSampler;
uniform sampler2D NearSampler;   // lightly blurred item  -> bright rim hugging the item
uniform sampler2D WideSampler;   // heavily blurred item  -> soft wide bloom
uniform sampler2D MaskSampler;   // the item itself (unblurred)

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform GlowConfig {
    float Intensity;     // overall strength
    float Whiten;        // 0 = pure item colour, 1 = pure white glow
    float NearStrength;  // strength of the tight rim
    float WideStrength;  // strength of the wide bloom
    float Spread;        // how far the glow reaches before fading
    float CoreBoost;     // how much glow is kept on top of the item itself
};

in vec2 texCoord;
out vec4 fragColor;

vec3 tintOf(vec4 c) {
    vec3 t = c.a > 0.0005 ? clamp(c.rgb / c.a, 0.0, 1.0) : vec3(1.0);
    t = max(t, vec3(0.25));                 // dark items still glow a little
    return mix(t, vec3(1.0), Whiten);
}

void main() {
    vec4 base = texture(MainSampler, texCoord);
    vec4 nearG = texture(NearSampler, texCoord);
    vec4 wideG = texture(WideSampler, texCoord);
    float mask = texture(MaskSampler, texCoord).a;

    float keep = 1.0 - mask * (1.0 - CoreBoost);
    vec3 add = tintOf(nearG) * clamp(nearG.a * Spread, 0.0, 1.0) * NearStrength
             + tintOf(wideG) * clamp(wideG.a * Spread, 0.0, 1.0) * WideStrength;
    add = clamp(add * keep * Intensity, 0.0, 1.0);

    // screen blend keeps bright scenes from blowing out
    fragColor = vec4(1.0 - (1.0 - base.rgb) * (1.0 - add), base.a);
    fragColor.rgb += OutSize.x * 0.0;       // keep SamplerInfo referenced
}
