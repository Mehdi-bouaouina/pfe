import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MetalsComparisonComponent } from './metals-comparison';

describe('MetalsComparisonComponent', () => {
  let component: MetalsComparisonComponent;
  let fixture: ComponentFixture<MetalsComparisonComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MetalsComparisonComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(MetalsComparisonComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
