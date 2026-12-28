#version 150

#moj_import <fog.glsl>
#moj_import <projectzero:water.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

// where the pictures of still water, running water and water behind glass lie in the block atlas
uniform vec4 Still;
uniform vec4 Flow;
uniform vec4 Side;
uniform sampler2D Cover; // where the moving sea lies over the blocks (client/sea/swell/SeaSheet)
uniform vec3 Sheet;      // height of its still water from the camera, how far it goes, blocks the cover holds

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 place;
in vec3 light;
in float open;

out vec4 fragColor;

bool within(vec4 r) { return texCoord0.x >= r.x && texCoord0.y >= r.y && texCoord0.x <= r.z && texCoord0.y <= r.w; }

void main() {
    bool still = false, wet = false;
    if (Look.x > 0.5) {
        still = within(Still);
        wet = still || within(Flow) || within(Side);
    }
    if (!wet) {
        vec4 color = texture(Sampler0, texCoord0) * vertexColor * vec4(light, 1.0) * ColorModulator;
        fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
        return;
    }
    vec3 flat_ = normalize(cross(dFdx(place), dFdy(place)));
    vec2 at = place.xz + Cam.xz;
    // the sea's own sheet is drawn over this in a moment
    if (Sheet.y > 0.0 && abs(flat_.y) > 0.9 && abs(place.y - Sheet.x) < 0.05 && max(abs(place.x), abs(place.z)) < Sheet.y && all(greaterThan(texture(Cover, at / Sheet.z).ba, vec2(0.9, 0.92)))) discard;

    vec3 kind = texture(Kinds, at / 1024.0).rgb * vec3(2.0, 4.0, 2.0);
    vec4 c;
    if (abs(flat_.y) > 0.35) {
        vec3 r = ripples(at, kind.x);
        float white = 0.0;
        vec2 slope = r.xy;
        if (!still) {
            // running down a step: the block's own picture shows which way
            float streak = texture(Sampler0, texCoord0).r;
            slope += vec2(dFdx(streak), dFdy(streak)) * 0.6 + flat_.xz * sign(flat_.y);
            white = smoothstep(0.55, 0.95, streak) * 0.5 * clamp((1.0 - abs(flat_.y)) * 5.0, 0.0, 1.0);
        }
        c = water(place, normalize(vec3(-slope.x, 1.0, -slope.y)), vertexColor.rgb, light, open * open, kind, white, 4.0, FogColor.rgb);
    } else {
        // the side of a fall, or water behind glass
        float streak = texture(Sampler0, texCoord0).r;
        vec2 uv = gl_FragCoord.xy * Lens.zw;
        float here = 1.0 / gl_FragCoord.w, through = max(blocksOff(texture(SceneDepth, uv).r) - here, 0.0);
        vec3 left = exp(-thirst(vertexColor.rgb, kind.y) * (0.6 + min(through, 60.0)));
        vec3 body = mix(depths(vertexColor.rgb, kind.y) * light, texture(Scene, uv + (streak - 0.6) * 0.02 / (1.0 + here * 0.1)).rgb, left);
        body += vertexColor.rgb * light * 0.16;
        c = vec4(mix(body, light * vec3(0.80, 0.90, 0.96), 0.55 * smoothstep(0.55, 1.0, streak)), 1.0);
    }
    fragColor = linear_fog(c, vertexDistance, FogStart, FogEnd, FogColor);
}
