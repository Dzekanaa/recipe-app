import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { API_URL } from '../../../core/api';
import { ReportDialogComponent } from './report-dialog.component';

describe('ReportDialogComponent', () => {
  const url = `${API_URL}/users/me/complaints`;
  let fixture: ComponentFixture<ReportDialogComponent>;
  let http: HttpTestingController;
  let closed: number;

  beforeEach(async () => {
    // jsdom does not fully support <dialog>
    HTMLDialogElement.prototype.showModal = function () {
      this.open = true;
    };
    HTMLDialogElement.prototype.close = function () {
      this.open = false;
      this.dispatchEvent(new Event('close'));
    };

    TestBed.configureTestingModule({
      imports: [ReportDialogComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ReportDialogComponent);
    fixture.componentRef.setInput('type', 'RECIPE');
    fixture.componentRef.setInput('targetId', 5);
    fixture.componentRef.setInput('targetTitle', 'Apple pie');
    closed = 0;
    fixture.componentInstance.closed.subscribe(() => closed++);
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function element<T extends Element>(selector: string): T {
    return fixture.nativeElement.querySelector(selector) as T;
  }

  async function chooseReasonAndSend(): Promise<void> {
    const select = element<HTMLSelectElement>('select');
    select.selectedIndex = 4; // 0 is the placeholder
    select.dispatchEvent(new Event('change'));
    element<HTMLButtonElement>('button[type=submit]').click();
    await fixture.whenStable();
  }

  it('opens when rendered', () => {
    expect(element<HTMLDialogElement>('dialog').open).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Apple pie');
  });

  it('requires a reason', async () => {
    element<HTMLButtonElement>('button[type=submit]').click();
    await fixture.whenStable();

    http.expectNone(url);
    expect(fixture.nativeElement.textContent).toContain('Choose the reason for the report.');
  });

  it('sends the report and closes', async () => {
    element<HTMLInputElement>('input[type=checkbox]').click();
    await chooseReasonAndSend();

    const request = http.expectOne(url);
    expect(request.request.body).toEqual({
      type: 'RECIPE',
      targetId: 5,
      reason: 'SPAM',
      explanation: null,
      imageReported: true,
    });
    request.flush({});
    expect(closed).toBe(1);
  });

  it('stays open and shows the message when the backend refuses', async () => {
    await chooseReasonAndSend();
    http
      .expectOne(url)
      .flush({ status: 409, message: 'Already reported.' }, { status: 409, statusText: 'Conflict' });
    await fixture.whenStable();

    expect(closed).toBe(0);
    expect(fixture.nativeElement.textContent).toContain('Already reported.');
  });
});
