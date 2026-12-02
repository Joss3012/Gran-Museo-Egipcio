package com.museo.egipcio.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

/**
 * Genera el QR en el propio servidor con ZXing (sin servicios externos).
 * Contiene solo una referencia de compra: ni datos personales ni de sesión.
 */
@Service
public class CodigoQrService {

    public static final String PREFIJO = "GME:COMPRA:";
    private static final int TAMANO = 300;

    public String contenido(String codigoCompra) {
        return PREFIJO + codigoCompra;
    }

    public byte[] generarPng(String codigoCompra) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(contenido(codigoCompra), BarcodeFormat.QR_CODE, TAMANO, TAMANO,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 2));
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        } catch (WriterException excepcion) {
            throw new IllegalStateException("No se pudo generar el código QR", excepcion);
        } catch (IOException excepcion) {
            throw new UncheckedIOException(excepcion);
        }
    }
}
