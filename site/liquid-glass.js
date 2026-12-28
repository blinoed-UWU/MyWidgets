/* Real-time WebGL 2.0 Liquid Glass optical refraction lab for MyWidgets.
 * Inspired by liquid-glass-js fragment shader uniforms:
 *   edgeIntensity, rimIntensity, baseIntensity, blurRadius, tintOpacity, rippleEffect
 * Gracefully falls back when WebGL 2.0 is unavailable.
 */
(function () {
  function initLiquidGlassLab() {
    const canvas = document.getElementById("gl-glass-canvas");
    const fallback = document.getElementById("glass-lab-fallback");
    if (!canvas) return;

    const gl = canvas.getContext("webgl2", { antialias: true, alpha: false });
    if (!gl) {
      canvas.style.display = "none";
      if (fallback) fallback.hidden = false;
      return;
    }

    const vertSrc = `#version 300 es
      in vec2 a_pos;
      out vec2 v_uv;
      void main() {
        v_uv = a_pos * 0.5 + 0.5;
        gl_Position = vec4(a_pos, 0.0, 1.0);
      }
    `;

    const fragSrc = `#version 300 es
      precision highp float;
      in vec2 v_uv;
      out vec4 fragColor;

      uniform vec2 u_res;
      uniform float u_time;
      uniform vec2 u_pointer;
      uniform float u_edge;
      uniform float u_blur;
      uniform float u_rim;

      // Signed distance to rounded rectangle
      float sdRoundRect(vec2 p, vec2 b, float r) {
        vec2 q = abs(p) - b + vec2(r);
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
      }

      // Rich procedural wallpaper field (high-contrast bands & crisp typography-like bars
      // so refraction and chromatic dispersion read unmistakably like real optical glass)
      vec3 sceneColor(vec2 uv, float t) {
        vec2 p = uv;
        vec3 base = mix(vec3(0.02, 0.04, 0.09), vec3(0.06, 0.14, 0.28), p.y);

        vec2 c1 = vec2(0.28 + 0.08 * sin(t * 0.35), 0.56 + 0.07 * cos(t * 0.28));
        vec2 c2 = vec2(0.72 + 0.09 * cos(t * 0.31), 0.42 + 0.08 * sin(t * 0.26));
        vec2 c3 = vec2(0.50 + 0.10 * sin(t * 0.22 + 1.4), 0.72 + 0.06 * cos(t * 0.33));

        base += vec3(0.08, 0.48, 0.96) * exp(-dot(p - c1, p - c1) * 8.5);
        base += vec3(0.06, 0.74, 0.62) * exp(-dot(p - c2, p - c2) * 9.0);
        base += vec3(0.95, 0.52, 0.16) * exp(-dot(p - c3, p - c3) * 11.5) * 0.85;

        // Crisp architectural grid lines so lens curvature visibly bends geometry
        vec2 grid = abs(fract(uv * vec2(18.0, 9.0) - 0.5) - 0.5) / fwidth(uv * vec2(18.0, 9.0));
        float line = 1.0 - min(min(grid.x, grid.y), 1.0);
        base += vec3(0.92, 0.95, 1.0) * line * 0.12;

        // Subtle luminous horizontal horizon bar
        float band = exp(-pow((uv.y - 0.52 - 0.03 * sin(uv.x * 5.0 + t * 0.5)) * 18.0, 2.0));
        base += vec3(0.85, 0.92, 1.0) * band * 0.28;

        return clamp(base, 0.0, 1.0);
      }

      void main() {
        float aspect = u_res.x / max(u_res.y, 1.0);
        vec2 p = (v_uv - u_pointer) * vec2(aspect, 1.0);
        vec2 halfSize = vec2(0.32, 0.21);
        float radius = 0.075;
        float d = sdRoundRect(p, halfSize, radius);

        vec3 bg = sceneColor(v_uv, u_time);
        if (d > 0.03) {
          fragColor = vec4(bg, 1.0);
          return;
        }

        // Soft outer drop shadow under the floating glass tile
        float shadow = smoothstep(0.03, -0.02, d) * 0.34;
        vec3 outCol = bg * (1.0 - shadow * step(0.0, d));

        if (d <= 0.0) {
          // Analytic surface normal along rounded bezel
          vec2 eps = vec2(0.0025, 0.0);
          vec2 grad = normalize(vec2(
            sdRoundRect(p + eps.xy, halfSize, radius) - sdRoundRect(p - eps.xy, halfSize, radius),
            sdRoundRect(p + eps.yx, halfSize, radius) - sdRoundRect(p - eps.yx, halfSize, radius)
          ));

          float edgeBand = smoothstep(-0.11, 0.0, d);
          float refractAmt = u_edge * (edgeBand * edgeBand * 1.85 + 0.14);
          vec2 disp = -grad * refractAmt;

          // Subtle RGB chromatic dispersion along the curved rim
          vec2 dispR = disp * 1.18;
          vec2 dispG = disp * 1.00;
          vec2 dispB = disp * 0.82;

          // 9-tap frosted Gaussian blur inside the glass
          float blurUv = (u_blur / 1000.0) * (0.45 + 0.55 * (1.0 - edgeBand));
          vec3 col = vec3(0.0);
          float wSum = 0.0;
          for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
              vec2 off = vec2(float(x), float(y)) * blurUv;
              float w = (x == 0 && y == 0) ? 0.25 : (x == 0 || y == 0) ? 0.125 : 0.0625;
              col.r += sceneColor(v_uv + dispR + off, u_time).r * w;
              col.g += sceneColor(v_uv + dispG + off, u_time).g * w;
              col.b += sceneColor(v_uv + dispB + off, u_time).b * w;
              wSum += w;
            }
          }
          col /= wSum;

          // Neutral glass tint + upper-left specular gleam + luminous rim caustic
          col = mix(col, vec3(0.95, 0.97, 1.0), 0.11);
          float fresnel = pow(smoothstep(-0.04, 0.0, d), 2.1);
          vec2 lightDir = normalize(vec2(-0.65, 0.76));
          float spec = pow(max(dot(grad, lightDir), 0.0), 3.0);
          float antiSpec = pow(max(dot(grad, -lightDir), 0.0), 4.0);
          col += vec3(1.0) * (fresnel * u_rim * (1.1 + 1.8 * spec));
          col += vec3(0.38, 0.68, 1.0) * (fresnel * u_rim * 0.9 * antiSpec);

          // Inner hairline contour
          float innerRim = smoothstep(-0.008, -0.001, d);
          col += vec3(1.0) * innerRim * 0.22;

          // Crisp AA blend with background
          float alpha = smoothstep(0.003, -0.003, d);
          outCol = mix(outCol, clamp(col, 0.0, 1.0), alpha);
        }

        fragColor = vec4(outCol, 1.0);
      }
    `;

    function compile(type, src) {
      const s = gl.createShader(type);
      gl.shaderSource(s, src);
      gl.compileShader(s);
      if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) {
        console.warn("Shader error:", gl.getShaderInfoLog(s));
        return null;
      }
      return s;
    }

    const vs = compile(gl.VERTEX_SHADER, vertSrc);
    const fs = compile(gl.FRAGMENT_SHADER, fragSrc);
    if (!vs || !fs) {
      canvas.style.display = "none";
      if (fallback) fallback.hidden = false;
      return;
    }

    const prog = gl.createProgram();
    gl.attachShader(prog, vs);
    gl.attachShader(prog, fs);
    gl.linkProgram(prog);
    if (!gl.getProgramParameter(prog, gl.LINK_STATUS)) {
      canvas.style.display = "none";
      if (fallback) fallback.hidden = false;
      return;
    }

    const buf = gl.createBuffer();
    gl.bindBuffer(gl.ARRAY_BUFFER, buf);
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([-1, -1, 1, -1, -1, 1, 1, 1]), gl.STATIC_DRAW);
    const locPos = gl.getAttribLocation(prog, "a_pos");
    gl.enableVertexAttribArray(locPos);
    gl.vertexAttribPointer(locPos, 2, gl.FLOAT, false, 0, 0);

    const uRes = gl.getUniformLocation(prog, "u_res");
    const uTime = gl.getUniformLocation(prog, "u_time");
    const uPtr = gl.getUniformLocation(prog, "u_pointer");
    const uEdge = gl.getUniformLocation(prog, "u_edge");
    const uBlur = gl.getUniformLocation(prog, "u_blur");
    const uRim = gl.getUniformLocation(prog, "u_rim");

    const state = {
      px: 0.5, py: 0.52,
      tx: 0.5, ty: 0.52,
      edge: 0.05, blur: 6.0, rim: 0.16,
      visible: true,
      reduced: window.matchMedia("(prefers-reduced-motion: reduce)").matches
    };

    const ctrlEdge = document.getElementById("ctrl-edge");
    const ctrlBlur = document.getElementById("ctrl-blur");
    const ctrlRim = document.getElementById("ctrl-rim");
    const valEdge = document.getElementById("val-edge");
    const valBlur = document.getElementById("val-blur");
    const valRim = document.getElementById("val-rim");

    if (ctrlEdge) ctrlEdge.addEventListener("input", () => { state.edge = parseFloat(ctrlEdge.value); valEdge.textContent = state.edge.toFixed(2); });
    if (ctrlBlur) ctrlBlur.addEventListener("input", () => { state.blur = parseFloat(ctrlBlur.value); valBlur.textContent = state.blur.toFixed(1); });
    if (ctrlRim) ctrlRim.addEventListener("input", () => { state.rim = parseFloat(ctrlRim.value); valRim.textContent = state.rim.toFixed(2); });

    const presets = {
      crystal: { edge: 0.05, blur: 6.0, rim: 0.16 },
      satin: { edge: 0.025, blur: 11.5, rim: 0.11 },
      deep: { edge: 0.095, blur: 4.0, rim: 0.26 }
    };
    document.querySelectorAll("[data-gl-preset]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const p = presets[btn.getAttribute("data-gl-preset")];
        if (!p) return;
        state.edge = p.edge; state.blur = p.blur; state.rim = p.rim;
        if (ctrlEdge) { ctrlEdge.value = String(p.edge); valEdge.textContent = p.edge.toFixed(2); }
        if (ctrlBlur) { ctrlBlur.value = String(p.blur); valBlur.textContent = p.blur.toFixed(1); }
        if (ctrlRim) { ctrlRim.value = String(p.rim); valRim.textContent = p.rim.toFixed(2); }
        document.querySelectorAll("[data-gl-preset]").forEach((x) => x.classList.toggle("is-active", x === btn));
      });
    });

    canvas.addEventListener("webglcontextlost", (e) => {
      e.preventDefault();
      canvas.style.display = "none";
      if (fallback) fallback.hidden = false;
    });

    function updatePointer(clientX, clientY) {
      const r = canvas.getBoundingClientRect();
      if (r.width <= 0 || r.height <= 0) return;
      state.tx = Math.min(0.84, Math.max(0.16, (clientX - r.left) / r.width));
      state.ty = Math.min(0.82, Math.max(0.24, 1.0 - (clientY - r.top) / r.height));
    }

    canvas.addEventListener("pointermove", (e) => updatePointer(e.clientX, e.clientY));
    canvas.addEventListener("pointerdown", (e) => updatePointer(e.clientX, e.clientY));
    canvas.addEventListener("pointerleave", () => { state.tx = 0.5; state.ty = 0.52; });

    function resize() {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const w = Math.max(1, Math.floor(canvas.clientWidth * dpr));
      const h = Math.max(1, Math.floor(canvas.clientHeight * dpr));
      if (canvas.width !== w || canvas.height !== h) {
        canvas.width = w;
        canvas.height = h;
      }
      gl.viewport(0, 0, w, h);
    }

    const io = new IntersectionObserver((entries) => {
      state.visible = entries.some((en) => en.isIntersecting);
    }, { threshold: 0.05 });
    io.observe(canvas);

    resize();
    window.addEventListener("resize", resize);

    let startTs = performance.now();
    function frame(now) {
      if (state.visible) {
        state.px += (state.tx - state.px) * 0.14;
        state.py += (state.ty - state.py) * 0.14;
        const t = state.reduced ? 0.8 : (now - startTs) * 0.001;
        gl.useProgram(prog);
        gl.uniform2f(uRes, canvas.width, canvas.height);
        gl.uniform1f(uTime, t);
        gl.uniform2f(uPtr, state.px, state.py);
        gl.uniform1f(uEdge, state.edge);
        gl.uniform1f(uBlur, state.blur);
        gl.uniform1f(uRim, state.rim);
        gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      }
      requestAnimationFrame(frame);
    }
    requestAnimationFrame(frame);
  }

  window.addEventListener("DOMContentLoaded", initLiquidGlassLab);
})();
