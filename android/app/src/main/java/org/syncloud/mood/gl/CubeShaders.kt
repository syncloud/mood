package org.syncloud.mood.gl

object CubeShaders {

    val FULLSCREEN_VERTEX = """
        #version 300 es
        void main() {
            vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
            gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
        }
    """.trimIndent()

    val BACKGROUND_FRAGMENT = """
        #version 300 es
        precision highp float;
        uniform vec2 uResolution;
        uniform float uTime;
        out vec4 outColor;

        float hash(vec2 p) {
            return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
        }

        void main() {
            vec2 frag = gl_FragCoord.xy;
            vec2 uv = frag / uResolution;
            float span = max(uResolution.x, uResolution.y);
            vec2 offset = (uv - vec2(0.5, 0.55)) * uResolution / span;
            float d = clamp(length(offset) / 0.75, 0.0, 1.0);
            vec3 colour = mix(vec3(0.086, 0.110, 0.259), vec3(0.012, 0.016, 0.043), d);

            float cellSize = span / 24.0;
            vec2 cell = floor(frag / cellSize);
            vec2 local = fract(frag / cellSize);
            float seed = hash(cell);
            vec2 position = vec2(hash(cell + 1.3), hash(cell + 7.1)) * 0.8 + 0.1;
            float radius = mix(1.2, 3.0, hash(cell + 3.7));
            float gap = length((local - position) * cellSize);
            float twinkle = 0.55 + 0.45 * sin(uTime * (0.6 + seed) + seed * 10.0);
            float star = step(0.55, seed) * smoothstep(radius, 0.0, gap) * (0.05 + 0.18 * twinkle * hash(cell + 5.5));
            colour += vec3(0.866, 0.894, 1.0) * star;
            outColor = vec4(colour, 1.0);
        }
    """.trimIndent()

    val CUBE_VERTEX = """
        #version 300 es
        layout(location = 0) in vec3 aPosition;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aUv;
        uniform mat4 uModel;
        uniform mat4 uView;
        uniform mat4 uProjection;
        out vec3 vNormal;
        out vec3 vEye;
        out vec2 vUv;

        void main() {
            vec4 eye = uView * uModel * vec4(aPosition, 1.0);
            vNormal = mat3(uModel) * aNormal;
            vEye = eye.xyz;
            vUv = aUv;
            gl_Position = uProjection * eye;
        }
    """.trimIndent()

    val CUBE_FRAGMENT = """
        #version 300 es
        precision highp float;
        in vec3 vNormal;
        in vec3 vEye;
        in vec2 vUv;
        uniform float uTime;
        uniform float uHue;
        uniform float uHasLabel;
        uniform sampler2D uLabel;
        uniform vec4 uMark;
        uniform vec4 uRipple;
        uniform float uUvPerDp;
        out vec4 outColor;

        const vec3 MARK_LIT = vec3(0.415, 0.940, 1.0);
        const vec3 MARK_ACCENT = vec3(0.220, 0.922, 1.0);

        vec3 drawMark(vec3 colour) {
            float d = distance(vUv, uMark.xy) / uUvPerDp;
            float breath = 0.5 + 0.5 * sin(uTime * mix(2.2, 7.0, uMark.w));
            float reach = 34.0 + 8.0 * breath;
            float glow = 1.0 - smoothstep(0.0, reach, d);
            colour += MARK_LIT * glow * glow * (0.55 + 0.25 * breath) + MARK_ACCENT * glow * 0.12;
            float ring = 1.0 - smoothstep(0.6, 1.6, abs(d - 13.0));
            colour = mix(colour, MARK_LIT, ring * 0.95);
            float core = 1.0 - smoothstep(3.8, 5.0, d);
            return mix(colour, vec3(1.0), core);
        }

        vec3 drawRipple(vec3 colour) {
            float d = distance(vUv, uRipple.xy) / uUvPerDp;
            for (int k = 0; k < 3; k++) {
                float phase = (uRipple.z - float(k) * 0.14) / 0.9;
                if (phase >= 0.0 && phase <= 1.0) {
                    float edge = 0.5 + (1.0 - phase);
                    float ring = 1.0 - smoothstep(edge, edge + 1.0, abs(d - (14.0 + 90.0 * phase)));
                    colour = mix(colour, MARK_LIT, ring * (1.0 - phase) * 0.7);
                }
            }
            return colour;
        }

        vec3 shiftHue(vec3 c, float angle) {
            mat3 toYiq = mat3(0.299, 0.596, 0.211, 0.587, -0.274, -0.523, 0.114, -0.322, 0.312);
            mat3 toRgb = mat3(1.0, 1.0, 1.0, 0.956, -0.272, -1.106, 0.621, -0.647, 1.703);
            vec3 yiq = toYiq * c;
            float cs = cos(angle);
            float sn = sin(angle);
            yiq.yz = mat2(cs, sn, -sn, cs) * yiq.yz;
            return toRgb * yiq;
        }

        float field(vec2 p, float t, float seed) {
            float a = sin(p.x * 1.6 + t * 0.9 + seed + sin(p.y * 2.1 - t * 0.6 + seed) * 1.3);
            float b = sin(p.y * 1.8 - t * 0.7 + seed * 1.7 + sin(p.x * 1.4 + t * 0.5) * 1.1);
            float c = sin((p.x - p.y) * 1.2 + t * 0.4 + seed * 0.6);
            return (a + b + c) / 6.0 + 0.5;
        }

        void main() {
            vec2 p = vUv * 2.0 - 1.0;
            float t = uTime * 0.11;
            float seed = uHue * 6.2832;
            float f = field(p, t, seed);
            float g = field(p * 1.3 + 2.0, t * 0.8, seed + 1.7);

            vec3 indigo = vec3(0.045, 0.040, 0.140);
            vec3 teal = vec3(0.030, 0.250, 0.290);
            vec3 violet = vec3(0.220, 0.085, 0.340);
            vec3 soft = vec3(0.50, 0.72, 0.85);
            vec3 colour = mix(indigo, teal, smoothstep(0.30, 0.85, f));
            colour = mix(colour, violet, smoothstep(0.45, 0.95, g) * 0.75);
            colour += soft * smoothstep(0.55, 0.95, f * g * 1.6) * 0.08;
            colour = max(shiftHue(colour, (uHue - 0.5) * 1.1), 0.0);

            vec4 label = texture(uLabel, vec2(vUv.x, 1.0 - vUv.y)) * uHasLabel;
            colour = label.rgb + colour * (1.0 - label.a);
            if (uRipple.w > 0.5) colour = drawRipple(colour);
            if (uMark.z > 0.5) colour = drawMark(colour);

            vec3 n = normalize(vNormal);
            vec3 v = normalize(-vEye);
            vec3 l = normalize(vec3(-0.45, 0.60, 0.66));
            float diffuse = max(dot(n, l), 0.0);
            vec3 h = normalize(l + v);
            float nh = max(dot(n, h), 0.0);
            float specular = pow(nh, 70.0) * 0.35 + pow(nh, 10.0) * 0.05;
            float fresnel = pow(1.0 - max(dot(n, v), 0.0), 3.0);
            vec3 r = reflect(-v, n);
            float sky = smoothstep(0.05, 1.0, r.y) * 0.07 + smoothstep(0.55, 1.0, r.y) * 0.06;

            vec3 lit = colour * (0.55 + 0.6 * diffuse);
            lit += vec3(0.85, 0.92, 1.0) * specular;
            lit += vec3(0.70, 0.85, 1.0) * sky;
            lit += vec3(0.35, 0.55, 0.78) * fresnel * 0.45;
            outColor = vec4(lit, 1.0);
        }
    """.trimIndent()
}
