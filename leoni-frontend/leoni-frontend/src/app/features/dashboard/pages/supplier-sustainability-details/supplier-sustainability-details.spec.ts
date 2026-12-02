import { ComponentFixture, TestBed } from '@angular/core/testing';

import { SupplierSustainabilityDetailsComponent } from './supplier-sustainability-details';

describe('SupplierSustainabilityDetailsComponent', () => {
  let component: SupplierSustainabilityDetailsComponent;
  let fixture: ComponentFixture<SupplierSustainabilityDetailsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SupplierSustainabilityDetailsComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(SupplierSustainabilityDetailsComponent);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
