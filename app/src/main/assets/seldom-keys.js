(() => {
  if (window.__seldomKeys || !window.SeldomKeys) return;

  const bridge = window.SeldomKeys;
  const OFF = 0, ONCE = 1, LOCKED = 2;
  const CODES = { Control: 'ControlLeft', Alt: 'AltLeft', Shift: 'ShiftLeft', Meta: 'MetaLeft' };
  const latch = { Control: OFF, Alt: OFF, Shift: OFF, Meta: OFF };

  const anyHeld = () => Object.values(latch).some((level) => level !== OFF);
  // Selkies takes untrusted key events at their word only in synthetic mode, as its own soft keys do.
  const synth = (value) => window.postMessage({ type: 'setSynth', value }, window.location.origin);
  const send = (type, key, code) => window.dispatchEvent(new KeyboardEvent(type, {
    key, code,
    ctrlKey: latch.Control !== OFF, altKey: latch.Alt !== OFF,
    shiftKey: latch.Shift !== OFF, metaKey: latch.Meta !== OFF,
    bubbles: true, cancelable: true,
  }));
  const report = () => bridge.postMessage(JSON.stringify(latch));

  const set = (mod, level) => {
    if ((latch[mod] === OFF) === (level === OFF)) {
      latch[mod] = level;
      return;
    }
    if (level !== OFF && !anyHeld()) synth(true);
    latch[mod] = level;
    send(level === OFF ? 'keyup' : 'keydown', mod, CODES[mod]);
    if (level === OFF && !anyHeld()) synth(false);
  };
  const release = (which) => {
    let changed = false;
    for (const mod in latch) {
      if (which(latch[mod])) {
        set(mod, OFF);
        changed = true;
      }
    }
    if (changed) report();
  };
  const releaseOnce = () => release((level) => level === ONCE);
  const releaseAll = () => release((level) => level !== OFF);

  const isModifier = (e) => /^(Control|Alt|Shift|Meta|OS)(Left|Right)$/.test(e.code);
  // Soft keyboards report keys as 229 with the text on the input event, so that is where the key lands.
  window.addEventListener('keyup', (e) => {
    if (e.keyCode === 229 || e.key === 'Unidentified' || e.key === 'Process' || isModifier(e)) return;
    setTimeout(releaseOnce, 0);
  }, true);
  window.addEventListener('input', () => setTimeout(releaseOnce, 0), true);
  window.addEventListener('blur', releaseAll);
  document.addEventListener('visibilitychange', () => { if (document.hidden) releaseAll(); }, true);

  window.__seldomKeys = {
    tap(mod) {
      if (!(mod in latch)) return;
      set(mod, (latch[mod] + 1) % 3);
      report();
    },
    press(key, code) {
      const holding = anyHeld();
      if (!holding) synth(true);
      send('keydown', key, code);
      setTimeout(() => {
        send('keyup', key, code);
        if (!holding && !anyHeld()) synth(false);
      }, 50);
    },
  };
  report();
})();
