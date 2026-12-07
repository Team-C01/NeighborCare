if (typeof Blob !== 'undefined' && typeof Blob.prototype.text !== 'function') {
  Object.defineProperty(Blob.prototype, 'text', {
    configurable: true,
    writable: true,
    value() {
      return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => {
          if (!(reader.result instanceof ArrayBuffer)) {
            reject(new TypeError('Impossibile leggere i byte del Blob'));
            return;
          }
          resolve(new TextDecoder().decode(reader.result));
        };
        reader.onerror = () => reject(
          reader.error ?? new Error('Lettura del Blob non riuscita'),
        );
        reader.onabort = () => reject(new Error('Lettura del Blob interrotta'));
        reader.readAsArrayBuffer(this);
      });
    },
  });
}
