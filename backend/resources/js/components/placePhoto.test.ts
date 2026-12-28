import { afterEach, expect, it, vi } from 'vitest';
import { preparePlacePhoto } from './placePhoto';

afterEach(() => vi.unstubAllGlobals());

it('redraws through a blob URL, uses the real Safari output type and releases the URL', async () => {
    const createObjectURL = vi.fn(() => 'blob:place');
    const revokeObjectURL = vi.fn();
    vi.stubGlobal('URL', { createObjectURL, revokeObjectURL });
    vi.stubGlobal(
        'Image',
        class {
            naturalWidth = 2400;
            naturalHeight = 1600;
            onload: (() => void) | null = null;
            onerror: (() => void) | null = null;
            set src(_value: string) {
                this.onload?.();
            }
        },
    );
    const context = { drawImage: vi.fn() };
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(context as unknown as CanvasRenderingContext2D);
    vi.spyOn(HTMLCanvasElement.prototype, 'toBlob').mockImplementation((callback) => {
        callback(new Blob(['jpeg'], { type: 'image/jpeg' }));
    });

    const result = await preparePlacePhoto(new File(['photo'], 'place.webp'), { x: 0.75, y: 0.25 });

    expect(result).toMatchObject({ name: 'place.jpg', type: 'image/jpeg' });
    expect(context.drawImage).toHaveBeenCalled();
    expect(createObjectURL).toHaveBeenCalledOnce();
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:place');
});

it('rejects a missing canvas context with a French message', async () => {
    vi.stubGlobal(
        'Image',
        class {
            naturalWidth = 100;
            naturalHeight = 100;
            onload: (() => void) | null = null;
            set src(_value: string) {
                this.onload?.();
            }
        },
    );
    vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(null);

    await expect(preparePlacePhoto(new File(['photo'], 'place.jpg'), { x: 0.5, y: 0.5 })).rejects.toThrow(
        'La photo ne peut pas être préparée.',
    );
});
