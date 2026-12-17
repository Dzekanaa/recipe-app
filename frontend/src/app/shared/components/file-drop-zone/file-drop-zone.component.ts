import { Component, computed, input, output, signal } from '@angular/core';

// A box that accepts files by drag and drop or by clicking (opens the file dialog).
// It only hands the files over; the parent checks their type and size and shows errors.
//
//   <app-file-drop-zone label="Main photo" accept="image/jpeg,image/png" (filesSelected)="onMain($event)" />
@Component({
  selector: 'app-file-drop-zone',
  template: `
    <label
      class="flex min-h-32 flex-col items-center justify-center gap-1 rounded-box border-2 border-dashed p-4 text-center transition focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-primary"
      [class]="stateClass()"
      (dragenter)="onDragOver($event)"
      (dragover)="onDragOver($event)"
      (dragleave)="onDragLeave($event)"
      (drop)="onDrop($event)"
    >
      <svg class="h-8 w-8 text-base-content/50" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none"
        stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
        <polyline points="17 8 12 3 7 8" />
        <line x1="12" y1="3" x2="12" y2="15" />
      </svg>
      <span class="text-sm font-semibold">{{ label() }}</span>
      <span class="text-xs text-base-content/60">
        {{ dragging() ? 'Drop to add' : 'Drag and drop here, or click to choose' }}
      </span>
      @if (hint()) {
        <span class="text-xs text-base-content/60">{{ hint() }}</span>
      }
      <input
        type="file"
        class="sr-only"
        [accept]="accept()"
        [multiple]="multiple()"
        [disabled]="disabled()"
        (change)="onSelected($event)"
      />
    </label>
  `,
})
export class FileDropZoneComponent {
  readonly label = input.required<string>();
  readonly accept = input('');
  readonly hint = input('');
  readonly multiple = input(false);
  readonly disabled = input(false);
  readonly invalid = input(false);

  readonly filesSelected = output<File[]>();

  protected readonly dragging = signal(false);

  protected readonly stateClass = computed(() => {
    if (this.disabled()) return 'cursor-not-allowed border-base-300 opacity-50';
    if (this.dragging()) return 'cursor-copy border-primary bg-primary/10';
    if (this.invalid()) return 'cursor-pointer border-error bg-error/5';
    return 'cursor-pointer border-base-300 hover:border-primary hover:bg-base-200/50';
  });

  protected onDragOver(event: DragEvent): void {
    event.preventDefault(); // needed, otherwise the browser opens the file instead of dropping it
    if (this.disabled()) return;
    if (event.dataTransfer) event.dataTransfer.dropEffect = 'copy';
    this.dragging.set(true);
  }

  protected onDragLeave(event: DragEvent): void {
    // moving over a child element also fires dragleave; only react when leaving the box
    const box = event.currentTarget as HTMLElement;
    if (!box.contains(event.relatedTarget as Node | null)) this.dragging.set(false);
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragging.set(false);
    if (this.disabled()) return;
    this.emit(Array.from(event.dataTransfer?.files ?? []));
  }

  protected onSelected(event: Event): void {
    const inputEl = event.target as HTMLInputElement;
    const files = Array.from(inputEl.files ?? []);
    inputEl.value = ''; // so choosing the same file again still fires (change)
    this.emit(files);
  }

  private emit(files: File[]): void {
    if (files.length === 0) return;
    this.filesSelected.emit(this.multiple() ? files : files.slice(0, 1));
  }
}
