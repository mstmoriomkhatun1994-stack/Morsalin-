package com.example.gl

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
    val programId: Int

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSrc)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)
        val linkStatus = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("ShaderProgram", "Link error: ${GLES30.glGetProgramInfoLog(programId)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
    }

    fun use() = GLES30.glUseProgram(programId)

    fun uniform(name: String): Int = GLES30.glGetUniformLocation(programId, name)

    fun delete() = GLES30.glDeleteProgram(programId)

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("ShaderProgram", "Compile error: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        const val LIT_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvp;
uniform mat4 uModel;

out vec3 vWorldPos;
out vec3 vNormal;
out vec3 vColor;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vNormal = normalize(mat3(uModel) * aNormal);
    vColor = aColor;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        const val LIT_FRAGMENT = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec3 vColor;

uniform sampler2D uDetailTex;
uniform float uUseTex;
uniform float uTexScale;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uCameraPos;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform vec3 uTintColor;
uniform float uTintMix;
uniform float uHitFlash;
uniform float uEnableSpecular;
uniform float uRoughness;
uniform float uMetallic;

out vec4 fragColor;

void main() {
    vec3 N = normalize(vNormal);
    vec3 L = normalize(uSunDir);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 H = normalize(L + V);

    vec3 baseCol = mix(vColor, uTintColor, uTintMix);
    float microTex = 0.5;
    if (uUseTex > 0.5) {
        vec2 uv = abs(N.y) > 0.55 ? vWorldPos.xz : (abs(N.x) > 0.55 ? vWorldPos.zy : vWorldPos.xy);
        microTex = texture(uDetailTex, uv * uTexScale).g;
        baseCol *= mix(0.83, 1.17, microTex);
    }

    float rawNdotL = dot(N, L);
    float ndotl = max(rawNdotL, 0.0);
    float wrapNdotL = mix(ndotl, clamp((rawNdotL + 0.32) / 1.32, 0.0, 1.0), step(uMetallic, 0.22) * 0.45);
    float ndotv = max(dot(N, V), 0.001);
    float ndoth = max(dot(N, H), 0.0);

    // Mobile PBR-lite Cook-Torrance inspired shading with Day/Sunset hemisphere bounce
    float hemi = N.y * 0.5 + 0.5;
    float cavityAo = mix(0.66, 1.0, clamp(hemi * 0.85 + 0.15, 0.0, 1.0));
    float sunsetWarmth = clamp((uSunColor.r - uSunColor.b) * 0.9, 0.0, 0.5);
    vec3 groundBounce = mix(vec3(0.21, 0.21, 0.25), vec3(0.32, 0.20, 0.16), sunsetWarmth);
    vec3 skyDome = mix(vec3(0.50, 0.57, 0.68), vec3(0.58, 0.42, 0.46), sunsetWarmth);
    vec3 skyAmbient = mix(groundBounce, skyDome, hemi) * cavityAo;

    float rough = clamp(uRoughness + (microTex - 0.5) * 0.14 * uUseTex, 0.14, 0.96);
    float shininess = mix(96.0, 8.0, rough * rough);
    vec3 F0 = mix(vec3(0.04), baseCol, uMetallic);
    vec3 fresnel = F0 + (1.0 - F0) * pow(1.0 - max(dot(H, V), 0.0), 4.0);

    vec3 diffuseAlbedo = baseCol * (1.0 - uMetallic * 0.72);
    vec3 sunDiffuse = diffuseAlbedo * uSunColor * wrapNdotL * 0.86;
    vec3 sunSpec = fresnel * uSunColor * pow(ndoth, shininess) * mix(0.95, 0.12, rough) * ndotl * uEnableSpecular;
    vec3 envRim = mix(vec3(0.02), skyDome * 0.34, hemi) * pow(1.0 - ndotv, 3.2) * uEnableSpecular;

    vec3 lit = diffuseAlbedo * skyAmbient + sunDiffuse + sunSpec + envRim;
    lit = mix(lit, vec3(1.0, 0.32, 0.22), uHitFlash);

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.65)), 0.0, 1.0);
    vec3 finalCol = mix(lit, uFogColor, fogFactor);

    fragColor = vec4(finalCol, 1.0);
}
"""

        const val WATER_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvp;
uniform mat4 uModel;

out vec3 vWorldPos;
out vec3 vColor;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vColor = aColor;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        const val WATER_FRAGMENT = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vColor;

uniform float uTime;
uniform float uQuality; // 0=low, 1=med/high
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uCameraPos;
uniform vec3 uSkyTop;
uniform vec3 uSkyHorizon;
uniform vec3 uFogColor;
uniform float uFogDensity;

out vec4 fragColor;

void main() {
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);
    vec3 N = vec3(0.0, 1.0, 0.0);

    if (uQuality > 0.5) {
        float w1 = sin(vWorldPos.x * 0.45 + uTime * 1.9) * cos(vWorldPos.z * 0.42 - uTime * 1.4);
        float w2 = sin((vWorldPos.x + vWorldPos.z) * 0.88 - uTime * 2.6);
        float w3 = cos((vWorldPos.x - vWorldPos.z) * 0.62 + uTime * 1.6);
        N = normalize(vec3((w1 + w2 * 0.5 + w3 * 0.25) * 0.095, 1.0, (w1 - w2 * 0.5 + w3 * 0.25) * 0.095));
    }

    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
    vec3 skyRef = mix(uSkyHorizon, uSkyTop, clamp(fresnel * 1.25, 0.1, 0.88));
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 76.0) * 0.92 * uQuality;
    float shimmer = pow(max(dot(N, H), 0.0), 18.0) * 0.14 * uQuality;

    vec3 shallowTint = vColor * mix(vec3(0.88, 0.95, 1.0), uSunColor, 0.25);
    vec3 waterCol = mix(shallowTint, skyRef, clamp(fresnel * 0.64 + 0.14, 0.14, 0.74)) + uSunColor * (spec + shimmer);

    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.45)), 0.0, 0.92);
    vec3 finalCol = mix(waterCol, uFogColor, fogFactor);
    fragColor = vec4(finalCol, 0.84);
}
"""

        const val UNLIT_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvp;
uniform mat4 uModel;

out vec3 vWorldPos;
out vec3 vColor;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vColor = aColor;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        const val UNLIT_FRAGMENT = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vColor;

uniform vec4 uColorAlpha;
uniform float uUseUniformColor;
uniform vec3 uCameraPos;
uniform vec3 uFogColor;
uniform float uFogDensity;

out vec4 fragColor;

void main() {
    vec3 col = mix(vColor, uColorAlpha.rgb, uUseUniformColor);
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.4)), 0.0, 0.85);
    vec3 finalCol = mix(col, uFogColor, fogFactor);
    fragColor = vec4(finalCol, uColorAlpha.a);
}
"""

        const val SKY_VERTEX = """#version 300 es
layout(location = 0) in vec2 aPos;
out vec2 vScreen;
void main() {
    vScreen = aPos;
    gl_Position = vec4(aPos, 0.9999, 1.0);
}
"""

        const val SKY_FRAGMENT = """#version 300 es
precision mediump float;
in vec2 vScreen;

uniform vec3 uSkyTop;
uniform vec3 uSkyHorizon;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uCamForward;
uniform vec3 uCamRight;
uniform vec3 uCamUp;
uniform float uTanHalfFov;
uniform float uAspect;
uniform float uTime;
uniform float uCloudDetail;

out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    vec3 ray = normalize(
        uCamForward +
        uCamRight * (vScreen.x * uAspect * uTanHalfFov) +
        uCamUp * (vScreen.y * uTanHalfFov)
    );
    float elev = clamp(ray.y, 0.0, 1.0);
    vec3 skyCol = mix(uSkyHorizon, uSkyTop, pow(elev, 0.56));

    // Sun disc, warm atmospheric glow & sunset horizon scattering
    vec3 L = normalize(uSunDir);
    float sunDot = max(dot(ray, L), 0.0);
    skyCol += uSunColor * pow(sunDot, 10.0) * 0.36;
    skyCol += mix(uSunColor, vec3(1.0, 0.97, 0.90), 0.45) * smoothstep(0.995, 0.9992, sunDot) * 1.15;

    // Animated layered clouds above horizon tinted by sun color
    if (uCloudDetail > 0.5 && ray.y > 0.03) {
        vec2 cloudUv = ray.xz / (ray.y + 0.18) * 1.55 + vec2(uTime * 0.015, uTime * 0.008);
        float n = noise(cloudUv) * 0.60 + noise(cloudUv * 2.4 + 4.1) * 0.40;
        float cloudMask = smoothstep(0.49, 0.77, n) * smoothstep(0.03, 0.24, ray.y);
        vec3 baseCloud = mix(vec3(0.96, 0.97, 1.0), uSkyHorizon * 1.15, 0.24);
        vec3 cloudCol = mix(baseCloud, uSunColor, pow(sunDot, 3.0) * 0.62);
        skyCol = mix(skyCol, cloudCol, cloudMask * 0.76);
    }

    fragColor = vec4(skyCol, 1.0);
}
"""

        const val INSTANCED_GRASS_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aColor;
layout(location = 3) in vec4 aInstance; // xyz + scale

uniform mat4 uVp;
uniform float uTime;

out vec3 vWorldPos;
out vec3 vColor;

void main() {
    float sway = sin(uTime * 2.2 + aInstance.x * 0.35 + aInstance.z * 0.35) * 0.14 * aPos.y;
    vec3 wp = aInstance.xyz + vec3(aPos.x * aInstance.w + sway, aPos.y * aInstance.w, aPos.z * aInstance.w);
    vWorldPos = wp;
    vColor = aColor;
    gl_Position = uVp * vec4(wp, 1.0);
}
"""

        const val INSTANCED_GRASS_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vWorldPos;
in vec3 vColor;

uniform vec3 uCameraPos;
uniform vec3 uFogColor;
uniform float uFogDensity;
uniform vec3 uGrassTint;

out vec4 fragColor;

void main() {
    vec3 col = vColor * uGrassTint;
    float dist = length(uCameraPos - vWorldPos);
    float fogFactor = clamp(1.0 - exp(-pow(dist * uFogDensity, 1.65)), 0.0, 1.0);
    fragColor = vec4(mix(col, uFogColor, fogFactor), 1.0);
}
"""

        const val INSTANCED_PARTICLE_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec2 aUv;
layout(location = 3) in vec4 aInstPosScale; // xyz + scale
layout(location = 4) in vec4 aInstColorAlpha; // rgba

uniform mat4 uVp;
uniform vec3 uCamRight;
uniform vec3 uCamUp;

out vec2 vUv;
out vec4 vColorAlpha;

void main() {
    vUv = aUv;
    vColorAlpha = aInstColorAlpha;
    vec3 wp = aInstPosScale.xyz + (uCamRight * aPos.x + uCamUp * aPos.y) * aInstPosScale.w;
    gl_Position = uVp * vec4(wp, 1.0);
}
"""

        const val INSTANCED_PARTICLE_FRAGMENT = """#version 300 es
precision mediump float;
in vec2 vUv;
in vec4 vColorAlpha;

uniform sampler2D uSpriteTex;
uniform float uUseSprite;

out vec4 fragColor;

void main() {
    if (uUseSprite > 0.5) {
        float a = texture(uSpriteTex, vUv).a * vColorAlpha.a;
        if (a < 0.02) discard;
        fragColor = vec4(vColorAlpha.rgb, a);
    } else {
        vec2 c = vUv * 2.0 - 1.0;
        float d = 1.0 - clamp(dot(c, c), 0.0, 1.0);
        if (d < 0.04) discard;
        fragColor = vec4(vColorAlpha.rgb, vColorAlpha.a * d);
    }
}
"""

        const val INSTANCED_SHADOW_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos; // xz flat quad (-0.5..0.5)
layout(location = 1) in vec2 aUv;
layout(location = 3) in vec4 aInstPosScale; // x, y, z, radius

uniform mat4 uVp;

out vec2 vUv;

void main() {
    vUv = aUv;
    vec3 wp = vec3(
        aInstPosScale.x + aPos.x * aInstPosScale.w,
        aInstPosScale.y + 0.04,
        aInstPosScale.z + aPos.z * aInstPosScale.w
    );
    gl_Position = uVp * vec4(wp, 1.0);
}
"""

        const val INSTANCED_SHADOW_FRAGMENT = """#version 300 es
precision mediump float;
in vec2 vUv;
uniform sampler2D uShadowTex;
out vec4 fragColor;
void main() {
    vec4 s = texture(uShadowTex, vUv);
    if (s.a < 0.02) discard;
    fragColor = s;
}
"""

        const val BILLBOARD_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvp;
out vec3 vLocalPos;
out vec3 vColor;

void main() {
    vLocalPos = aPos;
    vColor = aColor;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        const val BILLBOARD_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vLocalPos;
in vec3 vColor;

uniform float uTime;
uniform vec3 uAccentColor;
uniform float uPhaseOffset;

out vec4 fragColor;

void main() {
    float scan = sin(vLocalPos.y * 42.0 - uTime * 5.0 + uPhaseOffset) * 0.5 + 0.5;
    float pulse = sin(uTime * 2.4 + uPhaseOffset) * 0.5 + 0.5;
    float sweep = smoothstep(0.75, 1.0, sin(vLocalPos.x * 3.0 - uTime * 2.2 + uPhaseOffset));
    float border = step(0.88, abs(vLocalPos.x)) + step(0.84, abs(vLocalPos.y));

    vec3 baseCol = mix(vec3(0.05, 0.10, 0.18), uAccentColor, 0.25 + 0.35 * sweep);
    baseCol += uAccentColor * (scan * 0.22 + pulse * 0.18);
    if (border > 0.5) {
        baseCol = mix(uAccentColor, vec3(1.0, 0.92, 0.72), 0.35);
    }
    fragColor = vec4(baseCol, 0.90);
}
"""

        const val HANGAR_FLOOR_VERTEX = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec3 aColor;

uniform mat4 uMvp;
uniform mat4 uModel;

out vec3 vWorldPos;
out vec3 vColor;

void main() {
    vec4 wp = uModel * vec4(aPos, 1.0);
    vWorldPos = wp.xyz;
    vColor = aColor;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        const val HANGAR_FLOOR_FRAGMENT = """#version 300 es
precision mediump float;
in vec3 vWorldPos;
in vec3 vColor;

uniform vec3 uCameraPos;
uniform vec3 uSunDir;
uniform float uAlpha;
uniform float uTime;

out vec4 fragColor;

void main() {
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);
    vec3 N = vec3(0.0, 1.0, 0.0);

    // Subtle futuristic metallic deck plate grid & center runway light strip
    vec2 gx = abs(fract(vWorldPos.xz * 0.5) - 0.5);
    float gridLine = 1.0 - smoothstep(0.0, 0.035, min(gx.x, gx.y));
    float runwayMask = smoothstep(0.65, 0.15, abs(vWorldPos.x)) * step(1.4, vWorldPos.z);
    float chevron = smoothstep(0.55, 0.95, sin(vWorldPos.z * 2.2 - uTime * 2.6)) * runwayMask;

    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 48.0) * 0.55;

    vec3 col = vColor + vec3(0.06, 0.14, 0.22) * gridLine;
    col += vec3(0.08, 0.52, 0.72) * chevron * 0.55;
    col += vec3(0.75, 0.85, 0.98) * fresnel * 0.28 + vec3(1.0, 0.94, 0.82) * spec;

    fragColor = vec4(col, uAlpha);
}
"""
    }
}

