import { APP_SCREENS, BUILD_COMMANDS } from './data/content';
import { initMotion } from './motion/animations';

function initMobileNav(): void {
  const toggle = document.querySelector<HTMLButtonElement>('[data-menu-toggle]');
  const drawer = document.querySelector<HTMLElement>('[data-mobile-nav]');
  if (!toggle || !drawer) return;

  const close = () => {
    drawer.classList.remove('is-open');
    toggle.setAttribute('aria-expanded', 'false');
    toggle.setAttribute('aria-label', 'Open navigation menu');
  };

  toggle.addEventListener('click', () => {
    const isOpen = drawer.classList.toggle('is-open');
    toggle.setAttribute('aria-expanded', String(isOpen));
    toggle.setAttribute('aria-label', isOpen ? 'Close navigation menu' : 'Open navigation menu');
  });

  drawer.querySelectorAll('a').forEach((link) => {
    link.addEventListener('click', close);
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && drawer.classList.contains('is-open')) {
      close();
      toggle.focus();
    }
  });
}

function initScreenSwitcher(): void {
  const tabs = Array.from(document.querySelectorAll<HTMLButtonElement>('[data-screen-tab]'));
  const images = Array.from(document.querySelectorAll<HTMLImageElement>('[data-screen-img]'));
  const description = document.querySelector<HTMLParagraphElement>('[data-screen-description]');
  if (tabs.length === 0 || images.length === 0 || !description) return;

  const selectScreen = (screenId: string, focusTab = false) => {
    const screen = APP_SCREENS.find((item) => item.id === screenId);
    if (!screen) return;

    tabs.forEach((tab) => {
      const selected = tab.dataset.screenTab === screenId;
      tab.setAttribute('aria-selected', String(selected));
      tab.tabIndex = selected ? 0 : -1;
      if (selected && focusTab) {
        tab.focus();
      }
    });

    images.forEach((img) => {
      const active = img.dataset.screenImg === screenId;
      img.classList.toggle('is-active', active);
      img.setAttribute('aria-hidden', String(!active));
    });

    description.textContent = screen.description;
  };

  tabs.forEach((tab, index) => {
    tab.addEventListener('click', () => {
      if (tab.dataset.screenTab) {
        selectScreen(tab.dataset.screenTab);
      }
    });

    tab.addEventListener('keydown', (event) => {
      if (event.key === 'ArrowDown' || event.key === 'ArrowRight') {
        event.preventDefault();
        const next = tabs[(index + 1) % tabs.length];
        if (next.dataset.screenTab) selectScreen(next.dataset.screenTab, true);
      } else if (event.key === 'ArrowUp' || event.key === 'ArrowLeft') {
        event.preventDefault();
        const prev = tabs[(index - 1 + tabs.length) % tabs.length];
        if (prev.dataset.screenTab) selectScreen(prev.dataset.screenTab, true);
      } else if (event.key === 'Home') {
        event.preventDefault();
        if (tabs[0].dataset.screenTab) selectScreen(tabs[0].dataset.screenTab, true);
      } else if (event.key === 'End') {
        event.preventDefault();
        const last = tabs[tabs.length - 1];
        if (last.dataset.screenTab) selectScreen(last.dataset.screenTab, true);
      }
    });
  });
}

function initBuildCommands(): void {
  const tabs = Array.from(document.querySelectorAll<HTMLButtonElement>('[data-os-tab]'));
  const codeEl = document.querySelector<HTMLElement>('[data-build-code]');
  const copyBtn = document.querySelector<HTMLButtonElement>('[data-copy-cmd]');
  const copyLabel = document.querySelector<HTMLSpanElement>('[data-copy-label]');
  if (tabs.length === 0 || !codeEl || !copyBtn || !copyLabel) return;

  let currentOs: 'powershell' | 'unix' = 'powershell';
  let resetTimer: number | undefined;

  const setOs = (os: 'powershell' | 'unix') => {
    currentOs = os;
    codeEl.textContent = BUILD_COMMANDS[os];
    tabs.forEach((tab) => {
      tab.setAttribute('aria-selected', String(tab.dataset.osTab === os));
    });
  };

  tabs.forEach((tab) => {
    tab.addEventListener('click', () => {
      const os = tab.dataset.osTab;
      if (os === 'powershell' || os === 'unix') {
        setOs(os);
      }
    });
  });

  copyBtn.addEventListener('click', async () => {
    const text = BUILD_COMMANDS[currentOs];
    try {
      await navigator.clipboard.writeText(text);
      copyBtn.classList.add('is-copied');
      copyLabel.textContent = 'Copied';
      if (resetTimer) window.clearTimeout(resetTimer);
      resetTimer = window.setTimeout(() => {
        copyBtn.classList.remove('is-copied');
        copyLabel.textContent = 'Copy';
      }, 1800);
    } catch {
      copyLabel.textContent = 'Select manually';
      if (resetTimer) window.clearTimeout(resetTimer);
      resetTimer = window.setTimeout(() => {
        copyLabel.textContent = 'Copy';
      }, 2200);
    }
  });
}

initMobileNav();
initScreenSwitcher();
initBuildCommands();
initMotion();
