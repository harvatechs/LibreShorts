import { gsap } from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';

gsap.registerPlugin(ScrollTrigger);

export function initMotion(): void {
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const header = document.querySelector<HTMLElement>('.site-header');

  // Sticky header border transition
  if (header) {
    const syncHeader = () => {
      header.classList.toggle('is-scrolled', window.scrollY > 12);
    };
    syncHeader();
    window.addEventListener('scroll', syncHeader, { passive: true });
  }

  if (prefersReduced) {
    return;
  }

  // Hero entrance (starts near visible, settles calmly)
  const heroItems = document.querySelectorAll<HTMLElement>('[data-hero]');
  if (heroItems.length > 0) {
    gsap.from(heroItems, {
      opacity: 0,
      y: 16,
      duration: 0.65,
      ease: 'power3.out',
      stagger: 0.08,
      clearProps: 'transform,opacity',
    });
  }

  // Once-only subtle scroll reveals
  const revealItems = document.querySelectorAll<HTMLElement>('[data-reveal]');
  revealItems.forEach((el) => {
    gsap.from(el, {
      opacity: 0,
      y: 18,
      duration: 0.6,
      ease: 'power3.out',
      clearProps: 'transform,opacity',
      scrollTrigger: {
        trigger: el,
        start: 'top 88%',
        once: true,
      },
    });
  });
}
