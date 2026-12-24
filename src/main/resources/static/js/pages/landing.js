import { stagger } from '/js/ui.js';

// Scroll-reveal: sections fade in as they come into view
document.querySelectorAll('.features, .steps').forEach((group) => stagger(group.children));
const items = document.querySelectorAll('.reveal-on-scroll');

if ('IntersectionObserver' in window) {
  const observer = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add('in-view');
        observer.unobserve(entry.target);
      }
    });
  }, { threshold: 0.15 });
  items.forEach((item) => observer.observe(item));
} else {
  items.forEach((item) => item.classList.add('in-view'));
}
