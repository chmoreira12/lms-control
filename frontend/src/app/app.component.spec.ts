import { TestBed } from '@angular/core/testing';
import { AppComponent } from './app.component';

describe('application shell', () => {
  it('renders the LMS Control title', () => {
    const fixture = TestBed.createComponent(AppComponent);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('LMS Control');
  });
});
