#version 120
uniform sampler2D texture; uniform vec3 sunPosition; uniform vec3 moonPosition; uniform int worldTime;
varying vec2 uv; varying vec2 lm; varying vec4 tint; varying vec3 n;
/* DRAWBUFFERS:01 */
void main() {
  vec4 c = texture2D(texture, uv) * tint;
  if (c.a < 0.02) discard;
  bool night = worldTime > 12800 && worldTime < 23200;
  vec3 l = normalize(night ? moonPosition : sunPosition);
  float d = max(dot(n, l), 0.0) * smoothstep(0.1, 1.0, lm.y);
  vec3 light = vec3(0.10) + (night ? vec3(0.12, 0.16, 0.28) : vec3(1.1, 1.0, 0.85)) * d + vec3(0.25, 0.3, 0.4) * lm.y * (night ? 0.3 : 1.0) + vec3(1.3, 0.95, 0.6) * pow(lm.x, 4.0);
  gl_FragData[0] = vec4(c.rgb * light, c.a);
  gl_FragData[1] = vec4(n * 0.5 + 0.5, 1.0);
}
