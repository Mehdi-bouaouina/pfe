import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SupplierScore } from './supplier-score';

describe('SupplierScore', () => {
  let component: SupplierScore;
  let fixture: ComponentFixture<SupplierScore>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SupplierScore],
    }).compileComponents();

    fixture = TestBed.createComponent(SupplierScore);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
