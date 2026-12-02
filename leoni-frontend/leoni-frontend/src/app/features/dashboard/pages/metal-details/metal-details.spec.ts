import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MetalDetailsComponent } from './metal-details';

describe('MetalDetails', () => {
  let component: MetalDetailsComponent;
  let fixture: ComponentFixture<MetalDetailsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MetalDetailsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(MetalDetailsComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
