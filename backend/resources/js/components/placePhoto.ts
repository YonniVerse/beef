const MAX_WIDTH = 1600;
const ASPECT_RATIO = 16 / 9;
const QUALITY = 0.9;

export type CropPosition = { x: number; y: number };

export async function preparePlacePhoto(file: File, position: CropPosition = { x: 0.5, y: 0.5 }): Promise<File> {
    const blob = await drawPlacePhoto(file, position);
    const type = blob.type === 'image/webp' ? 'image/webp' : 'image/jpeg';
    const extension = type === 'image/webp' ? 'webp' : 'jpg';

    return new File([blob], `place.${extension}`, { type });
}

async function drawPlacePhoto(file: File, position: CropPosition): Promise<Blob> {
    const image = await loadImage(file);
    const width = Math.min(MAX_WIDTH, image.naturalWidth);
    const sourceHeight = Math.min(image.naturalHeight, image.naturalWidth / ASPECT_RATIO);
    const sourceWidth = sourceHeight * ASPECT_RATIO;
    const outputWidth = Math.max(1, Math.floor(Math.min(width, sourceWidth)));
    const outputHeight = Math.max(1, Math.round(outputWidth / ASPECT_RATIO));
    const cropX = (image.naturalWidth - sourceWidth) * clamp(position.x);
    const cropY = (image.naturalHeight - sourceHeight) * clamp(position.y);
    const canvas = document.createElement('canvas');
    canvas.width = outputWidth;
    canvas.height = outputHeight;
    const context = canvas.getContext('2d');
    if (context === null) throw new Error('La photo ne peut pas être préparée.');

    context.drawImage(image, cropX, cropY, sourceWidth, sourceHeight, 0, 0, outputWidth, outputHeight);

    const preferred = await canvasToBlob(canvas, 'image/webp');
    if (preferred.type === 'image/webp') return preferred;

    return canvasToBlob(canvas, 'image/jpeg');
}

function loadImage(file: File): Promise<HTMLImageElement> {
    const url = URL.createObjectURL(file);

    return new Promise((resolve, reject) => {
        const image = new Image();
        image.onload = () => {
            URL.revokeObjectURL(url);
            resolve(image);
        };
        image.onerror = () => {
            URL.revokeObjectURL(url);
            reject(new Error('La photo est illisible.'));
        };
        try {
            image.src = url;
        } catch {
            URL.revokeObjectURL(url);
            reject(new Error('La photo est illisible.'));
        }
    });
}

function canvasToBlob(canvas: HTMLCanvasElement, type: string): Promise<Blob> {
    return new Promise((resolve, reject) => {
        canvas.toBlob(
            (result) => (result === null ? reject(new Error('La photo ne peut pas être préparée.')) : resolve(result)),
            type,
            QUALITY,
        );
    });
}

function clamp(value: number): number {
    return Math.min(1, Math.max(0, value));
}
