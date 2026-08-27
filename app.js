/**
 * Dynamic Island Simulator - Exact Hitbox Intersection Engine
 */

// Global App State
const state = {
  currentScenario: 'idle', // 'idle' | 'music' | 'call' | 'timer' | 'charging' | 'faceid' | 'split'
  isExpanded: false,
  deviceMode: 'iphone',    // 'iphone' | 'android'
  isPlayingMusic: true,
  musicProgress: 35,
  soundEnabled: true
};

// DOM References
const phoneViewport = document.getElementById('phoneViewport');
const phoneFrame = document.getElementById('phoneFrame');
const dynamicIsland = document.getElementById('dynamicIsland');
const islandBubble = document.getElementById('islandBubble');
const statusTime = document.getElementById('statusTime');
const hitboxClock = document.getElementById('hitboxClock');
const hitboxSignal = document.getElementById('hitboxSignal');
const hitboxWifi = document.getElementById('hitboxWifi');
const hitboxBattery = document.getElementById('hitboxBattery');
const hsClock = document.getElementById('hsClock');
const hsDate = document.getElementById('hsDate');
const slotLeading = document.getElementById('slotLeading');
const slotTrailing = document.getElementById('slotTrailing');
const hardwareCutout = document.getElementById('hardwareCutout');

// Inspector & Slider
const valIslandWidth = document.getElementById('valIslandWidth');
const statusClockVal = document.getElementById('statusClockVal');
const statusSignalVal = document.getElementById('statusSignalVal');
const statusWifiVal = document.getElementById('statusWifiVal');
const statusBatteryVal = document.getElementById('statusBatteryVal');
const widthSlider = document.getElementById('widthSlider');
const sliderValBadge = document.getElementById('sliderValBadge');

// Web Audio API Synthesizer
let audioCtx = null;

function initAudio() {
  if (!audioCtx) {
    audioCtx = new (window.AudioContext || window.webkitAudioContext)();
  }
}

function playHapticPop() {
  if (!state.soundEnabled) return;
  try {
    initAudio();
    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = 'sine';
    osc.frequency.setValueAtTime(150, audioCtx.currentTime);
    osc.frequency.exponentialRampToValueAtTime(40, audioCtx.currentTime + 0.07);
    gain.gain.setValueAtTime(0.25, audioCtx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, audioCtx.currentTime + 0.07);
    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start();
    osc.stop(audioCtx.currentTime + 0.07);
  } catch (e) {}
}

function playMagSafeChime() {
  if (!state.soundEnabled) return;
  try {
    initAudio();
    const notes = [523.25, 659.25, 783.99, 1046.50];
    notes.forEach((freq, i) => {
      const osc = audioCtx.createOscillator();
      const gain = audioCtx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(freq, audioCtx.currentTime + (i * 0.05));
      gain.gain.setValueAtTime(0.12, audioCtx.currentTime + (i * 0.05));
      gain.gain.exponentialRampToValueAtTime(0.001, audioCtx.currentTime + (i * 0.05) + 0.35);
      osc.connect(gain);
      gain.connect(audioCtx.destination);
      osc.start(audioCtx.currentTime + (i * 0.05));
      osc.stop(audioCtx.currentTime + (i * 0.05) + 0.35);
    });
  } catch (e) {}
}

function playFaceIDChirp() {
  if (!state.soundEnabled) return;
  try {
    initAudio();
    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.type = 'triangle';
    osc.frequency.setValueAtTime(880, audioCtx.currentTime);
    osc.frequency.setValueAtTime(1174.66, audioCtx.currentTime + 0.06);
    gain.gain.setValueAtTime(0.15, audioCtx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, audioCtx.currentTime + 0.15);
    osc.connect(gain);
    gain.connect(audioCtx.destination);
    osc.start();
    osc.stop(audioCtx.currentTime + 0.15);
  } catch (e) {}
}

// --------------------------------------------------------------------------
// Real-time Clock
// --------------------------------------------------------------------------
function updateClock() {
  const now = new Date();
  const hours = String(now.getHours()).padStart(2, '0');
  const minutes = String(now.getMinutes()).padStart(2, '0');
  const timeStr = `${hours}:${minutes}`;
  statusTime.textContent = timeStr;
  hsClock.textContent = timeStr;

  const options = { weekday: 'long', month: 'long', day: 'numeric' };
  hsDate.textContent = now.toLocaleDateString('en-US', options);
}
setInterval(updateClock, 1000);
updateClock();

// --------------------------------------------------------------------------
// Exact AABB Hitbox Intersection Checker
// --------------------------------------------------------------------------
function checkHitboxIntersections(widthPx) {
  // Status bar width inside frame: ~381px
  const frameWidth = phoneFrame.offsetWidth || 381;
  const currentIslandWidth = widthPx || dynamicIsland.offsetWidth || 124;

  // Island horizontal bounds (centered in frame)
  const islandLeft = (frameWidth - currentIslandWidth) / 2;
  let islandRight = (frameWidth + currentIslandWidth) / 2;

  // If Split Bubble is active on the right, extend collision boundary
  if (state.currentScenario === 'split') {
    islandRight += 42; // island pill + gap + bubble diameter
  }

  // Exact Hitbox physical anchors:
  // - Hitbox Jam (Left): 20px to 68px (width ~48px)
  const clockRight = 68;

  // - Hitbox Sinyal (Right): ~272px to 288px
  const signalLeft = frameWidth - 109; // ~272px

  // - Hitbox Wi-Fi (Right): ~296px to 312px
  const wifiLeft = frameWidth - 85;   // ~296px

  // - Hitbox Baterai (Right): ~320px to 362px
  const batteryLeft = frameWidth - 61;// ~320px

  // Cushion: 3px for rounded radius touch
  const cushion = 3;

  const clockCollided = islandLeft <= (clockRight + cushion);
  const signalCollided = islandRight >= (signalLeft - cushion);
  const wifiCollided = islandRight >= (wifiLeft - cushion);
  const batteryCollided = islandRight >= (batteryLeft - cushion);

  hitboxClock.classList.toggle('collided', clockCollided);
  hitboxSignal.classList.toggle('collided', signalCollided);
  hitboxWifi.classList.toggle('collided', wifiCollided);
  hitboxBattery.classList.toggle('collided', batteryCollided);

  updateHitboxBadge(statusClockVal, !clockCollided);
  updateHitboxBadge(statusSignalVal, !signalCollided);
  updateHitboxBadge(statusWifiVal, !wifiCollided);
  updateHitboxBadge(statusBatteryVal, !batteryCollided);
}

function updateHitboxBadge(element, isSafe) {
  if (isSafe) {
    element.textContent = 'AMAN (Tampil)';
    element.style.color = '#30d158';
    element.style.background = 'rgba(48, 209, 88, 0.15)';
  } else {
    element.textContent = 'TERKENA (Hilang 0%)';
    element.style.color = '#ff453a';
    element.style.background = 'rgba(255, 69, 58, 0.15)';
  }
}

// --------------------------------------------------------------------------
// Manual Scrubber Slider Handler
// --------------------------------------------------------------------------
function onManualWidthSlide(widthPx) {
  widthPx = Number(widthPx);
  sliderValBadge.textContent = `${widthPx}px`;
  dynamicIsland.style.width = `${widthPx}px`;

  checkHitboxIntersections(widthPx);
  valIslandWidth.textContent = `${widthPx}px (Manual Scrub)`;
}

function clearManualOverride() {
  dynamicIsland.style.width = '';
}

// --------------------------------------------------------------------------
// Scenario State Switcher
// --------------------------------------------------------------------------
function triggerScenario(scenarioName) {
  clearManualOverride();
  state.currentScenario = scenarioName;
  state.isExpanded = false;

  document.querySelectorAll('.scenario-btn').forEach(btn => btn.classList.remove('active'));
  const btn = document.getElementById(`btnScene${capitalize(scenarioName)}`);
  if (btn) btn.classList.add('active');

  playHapticPop();
  renderState();
}

function capitalize(s) {
  return s.charAt(0).toUpperCase() + s.slice(1);
}

function renderState() {
  clearManualOverride();
  phoneViewport.className = 'phone-viewport';
  if (state.deviceMode === 'android') {
    phoneViewport.classList.add('mode-android');
  }

  slotLeading.innerHTML = '';
  slotTrailing.innerHTML = '';
  islandBubble.style.display = 'none';

  let currentWidth = 124;
  let stateClass = '';

  if (state.currentScenario === 'idle') {
    stateClass = 'state-idle';
    currentWidth = 124;
    valIslandWidth.textContent = '124px (IDLE)';
  } else if (state.currentScenario === 'music') {
    if (!state.isExpanded) {
      stateClass = 'state-music-compact';
      currentWidth = 215;
      slotLeading.innerHTML = `<img src="https://images.unsplash.com/photo-1514525253161-7a46d19cd819?q=80&w=100&auto=format&fit=crop" class="music-album-art-mini" alt="album">`;
      slotTrailing.innerHTML = `
        <div class="audio-visualizer ${state.isPlayingMusic ? 'playing' : 'paused'}">
          <div class="bar"></div>
          <div class="bar"></div>
          <div class="bar"></div>
          <div class="bar"></div>
        </div>`;
      valIslandWidth.textContent = '215px (COMPACT)';
    } else {
      stateClass = 'state-music-expanded';
      currentWidth = 368;
      valIslandWidth.textContent = '368px (FULL SHEET)';
    }
  } else if (state.currentScenario === 'call') {
    if (!state.isExpanded) {
      stateClass = 'state-call-compact';
      currentWidth = 220;
      slotLeading.innerHTML = `
        <div style="color: var(--green-accent); display: flex; align-items: center;">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M20.01 15.38c-1.23 0-2.42-.2-3.53-.56a.977.977 0 0 0-1.01.24l-1.57 1.97c-2.83-1.44-5.15-3.75-6.59-6.58l1.97-1.57c.28-.28.37-.67.25-1.02A11.36 11.36 0 0 1 8.5 4.31c0-.55-.45-1-1-1H4.01c-.55 0-1 .45-1 1 0 9.39 7.61 17 17 17 .55 0 1-.45 1-1v-3.49c0-.55-.45-1-1-1z"/></svg>
        </div>`;
      slotTrailing.innerHTML = `
        <div class="call-voice-wave">
          <div class="voice-bar"></div>
          <div class="voice-bar"></div>
          <div class="voice-bar"></div>
        </div>
        <span class="call-timer-text" style="margin-left: 6px;">00:42</span>`;
      valIslandWidth.textContent = '220px (COMPACT)';
    } else {
      stateClass = 'state-call-expanded';
      currentWidth = 368;
      valIslandWidth.textContent = '368px (EXPANDED)';
    }
  } else if (state.currentScenario === 'timer') {
    if (!state.isExpanded) {
      stateClass = 'state-timer-compact';
      currentWidth = 195;
      slotLeading.innerHTML = `
        <div class="timer-icon-badge">
          <svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61l1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42C16.07 4.74 14.12 4 12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9 9-4.03 9-9c0-2.12-.74-4.07-1.97-5.61zM12 20c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"/></svg>
        </div>`;
      slotTrailing.innerHTML = `<span class="timer-countdown" id="timerCompactText">14:58</span>`;
      valIslandWidth.textContent = '195px (COMPACT)';
    } else {
      stateClass = 'state-timer-expanded';
      currentWidth = 368;
      valIslandWidth.textContent = '368px (EXPANDED)';
    }
  } else if (state.currentScenario === 'charging') {
    stateClass = 'state-charging-alert';
    currentWidth = 255;
    slotLeading.innerHTML = `
      <div class="charging-icon-bolt">
        <svg width="17" height="17" viewBox="0 0 24 24" fill="currentColor"><path d="M7 2v11h3v9l7-12h-4l4-8z"/></svg>
      </div>`;
    slotTrailing.innerHTML = `<span class="charging-badge-text">85% MagSafe</span>`;
    valIslandWidth.textContent = '255px (ALERT)';
    playMagSafeChime();
    document.getElementById('batteryLevelBar').classList.add('charging');
  } else if (state.currentScenario === 'faceid') {
    stateClass = 'state-faceid';
    currentWidth = 165;
    valIslandWidth.textContent = '165px (SQUARE POP)';
    playFaceIDChirp();
    setTimeout(() => {
      if (state.currentScenario === 'faceid') {
        document.getElementById('faceidLabel').textContent = 'Unlocked';
        document.getElementById('faceidLabel').style.color = 'var(--green-accent)';
      }
    }, 1200);
  } else if (state.currentScenario === 'split') {
    stateClass = 'state-split';
    currentWidth = 160;
    slotLeading.innerHTML = `<img src="https://images.unsplash.com/photo-1514525253161-7a46d19cd819?q=80&w=100&auto=format&fit=crop" class="music-album-art-mini" alt="album">`;
    slotTrailing.innerHTML = `
      <div class="audio-visualizer playing">
        <div class="bar"></div>
        <div class="bar"></div>
      </div>`;
    
    islandBubble.style.display = 'flex';
    islandBubble.innerHTML = `
      <div style="color: var(--orange-accent); display: flex; align-items: center; justify-content: center;">
        <svg width="15" height="15" viewBox="0 0 24 24" fill="currentColor"><path d="M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61l1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42C16.07 4.74 14.12 4 12 4c-4.97 0-9 4.03-9 9s4.02 9 9 9 9-4.03 9-9c0-2.12-.74-4.07-1.97-5.61zM12 20c-3.87 0-7-3.13-7-7s3.13-7 7-7 7 3.13 7 7-3.13 7-7 7z"/></svg>
      </div>`;
    
    valIslandWidth.textContent = '160px + Bubble (SPLIT)';
  }

  if (state.currentScenario !== 'charging') {
    document.getElementById('batteryLevelBar').classList.remove('charging');
  }

  widthSlider.value = currentWidth;
  sliderValBadge.textContent = `${currentWidth}px`;
  phoneViewport.classList.add(stateClass);
  checkHitboxIntersections(currentWidth);
}

// --------------------------------------------------------------------------
// Island Tap / Expand
// --------------------------------------------------------------------------
dynamicIsland.addEventListener('click', (e) => {
  if (e.target.closest('.ctrl-btn') || e.target.closest('.call-action-btn') || e.target.closest('.scrubber-track')) {
    return;
  }
  if (state.currentScenario === 'idle') {
    triggerScenario('music');
    return;
  }
  if (state.currentScenario === 'charging' || state.currentScenario === 'faceid') {
    triggerScenario('idle');
    return;
  }
  state.isExpanded = !state.isExpanded;
  playHapticPop();
  renderState();
});

islandBubble.addEventListener('click', () => {
  triggerScenario('timer');
  state.isExpanded = true;
  renderState();
});

document.querySelector('.homescreen-content').addEventListener('click', (e) => {
  if (state.isExpanded && !e.target.closest('.dynamic-island')) {
    state.isExpanded = false;
    playHapticPop();
    renderState();
  }
});

// --------------------------------------------------------------------------
// Music & Call Controls
// --------------------------------------------------------------------------
const btnPlayPause = document.getElementById('btnPlayPause');
const playIcon = document.getElementById('playIcon');
const musicScrubber = document.getElementById('musicScrubber');
const musicProgress = document.getElementById('musicProgress');
const timeCurrent = document.getElementById('timeCurrent');

btnPlayPause.addEventListener('click', (e) => {
  e.stopPropagation();
  state.isPlayingMusic = !state.isPlayingMusic;
  playHapticPop();

  if (state.isPlayingMusic) {
    playIcon.innerHTML = `<path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/>`;
    document.querySelectorAll('.audio-visualizer').forEach(el => el.classList.remove('paused'));
  } else {
    playIcon.innerHTML = `<path d="M8 5v14l11-7z"/>`;
    document.querySelectorAll('.audio-visualizer').forEach(el => el.classList.add('paused'));
  }
});

musicScrubber.addEventListener('click', (e) => {
  e.stopPropagation();
  const rect = musicScrubber.getBoundingClientRect();
  const clickX = e.clientX - rect.left;
  const pct = Math.max(0, Math.min(100, (clickX / rect.width) * 100));
  state.musicProgress = pct;
  musicProgress.style.width = `${pct}%`;
  
  const totalSeconds = 230;
  const currentSec = Math.floor((pct / 100) * totalSeconds);
  const remainingSec = totalSeconds - currentSec;
  
  timeCurrent.textContent = formatTime(currentSec);
  document.getElementById('timeDuration').textContent = `-${formatTime(remainingSec)}`;
  playHapticPop();
});

function formatTime(s) {
  const m = Math.floor(s / 60);
  const sec = s % 60;
  return `${m}:${String(sec).padStart(2, '0')}`;
}

document.getElementById('btnDeclineCall').addEventListener('click', (e) => {
  e.stopPropagation();
  triggerScenario('idle');
});

document.getElementById('btnAcceptCall').addEventListener('click', (e) => {
  e.stopPropagation();
  document.getElementById('callStatusText').textContent = '00:43 • Connected';
  document.getElementById('callStatusText').style.color = 'var(--green-accent)';
  playHapticPop();
});

document.getElementById('btnCancelTimer').addEventListener('click', (e) => {
  e.stopPropagation();
  triggerScenario('idle');
});

document.getElementById('btnPauseTimer').addEventListener('click', (e) => {
  e.stopPropagation();
  playHapticPop();
});

function setDeviceMode(mode) {
  state.deviceMode = mode;
  document.getElementById('tabIPhone').classList.toggle('active', mode === 'iphone');
  document.getElementById('tabAndroid').classList.toggle('active', mode === 'android');

  if (mode === 'android') {
    hardwareCutout.innerHTML = `<div class="camera-lens"></div>`;
  } else {
    hardwareCutout.innerHTML = `<div class="sensor-cutout"></div><div class="camera-lens"></div>`;
  }

  playHapticPop();
  renderState();
}

function toggleHitboxDebug(checked) {
  phoneViewport.classList.toggle('show-hitboxes', checked);
}

document.getElementById('checkSound').addEventListener('change', (e) => {
  state.soundEnabled = e.target.checked;
});

// Initial Setup
renderState();
