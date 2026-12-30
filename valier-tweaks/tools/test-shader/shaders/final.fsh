#version 120
uniform sampler2D colortex0; uniform sampler2D colortex1; varying vec2 uv; uniform float viewWidth; uniform float viewHeight;
void main() {
  vec3 c = texture2D(colortex0, uv).rgb, b = vec3(0.0);
  for (int x = -4; x <= 4; x++) for (int y = -4; y <= 4; y++) { vec3 s = texture2D(colortex0, uv + vec2(x, y) * 2.0 / vec2(viewWidth, viewHeight)).rgb; b += max(s - 0.75, 0.0) / 81.0; }
  c += b * 1.2; c = c / (1.0 + c * 0.35);
  if (uv.x < 0.25 && uv.y < 0.25) c = texture2D(colortex1, uv * 4.0).rgb; // surface directions
  gl_FragColor = vec4(c, 1.0);
}
