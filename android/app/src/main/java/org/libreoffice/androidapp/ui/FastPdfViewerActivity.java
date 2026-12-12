/* -*- tab-width: 4; indent-tabs-mode: nil; c-basic-offset: 4 -*- */
/*
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package org.libreoffice.androidapp.ui;

import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import org.libreoffice.androidapp.R;
import org.libreoffice.androidlib.LOActivity;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ultra-fast native PDF viewer powered by android.graphics.pdf.PdfRenderer.
 * Opens PDFs in milliseconds with smooth pinch-to-zoom, page counter, fast-scroll,
 * and a one-tap "Edit PDF" handoff to LibreOfficeKit (LOActivity).
 */
public class FastPdfViewerActivity extends AppCompatActivity {

    private static final String TAG = "FastPdfViewerActivity";

    private Uri pdfUri;
    private ParcelFileDescriptor fileDescriptor;
    private PdfRenderer pdfRenderer;
    private ExecutorService renderExecutor;
    private Handler mainHandler;
    private LruCache<Integer, Bitmap> pageCache;

    private RecyclerView recyclerView;
    private LinearLayoutManager layoutManager;
    private TextView pageIndicator;
    private SeekBar fastScrollSeekBar;
    private boolean userScrubbing = false;
    private int pageCount = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fast_pdf_viewer);

        mainHandler = new Handler(Looper.getMainLooper());
        renderExecutor = Executors.newSingleThreadExecutor();

        final int maxMemoryKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
        final int cacheSizeKb = Math.max(8192, maxMemoryKb / 8);
        pageCache = new LruCache<Integer, Bitmap>(cacheSizeKb) {
            @Override
            protected int sizeOf(@NonNull Integer key, @NonNull Bitmap bitmap) {
                return bitmap.getByteCount() / 1024;
            }
        };

        Intent intent = getIntent();
        pdfUri = intent != null ? intent.getData() : null;
        if (pdfUri == null) {
            Toast.makeText(this, R.string.fast_pdf_open_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.fast_pdf_toolbar);
        String filename = RecentFilesAdapter.getUriFilename(this, pdfUri);
        if (filename == null || filename.isEmpty()) {
            filename = pdfUri.getLastPathSegment();
        }
        toolbar.setTitle(filename != null ? filename : getString(R.string.chip_filter_pdf));
        toolbar.setNavigationOnClickListener(v -> finish());

        MaterialButton editPdfBtn = findViewById(R.id.btn_edit_pdf);
        editPdfBtn.setOnClickListener(v -> launchFullLibreOfficeEditor());

        recyclerView = findViewById(R.id.pdf_pages_recycler);
        pageIndicator = findViewById(R.id.pdf_page_indicator);
        fastScrollSeekBar = findViewById(R.id.pdf_fast_scroll_seekbar);

        layoutManager = new LinearLayoutManager(this);
        recyclerView.setLayoutManager(layoutManager);

        try {
            fileDescriptor = getContentResolver().openFileDescriptor(pdfUri, "r");
            if (fileDescriptor == null) {
                throw new IOException("Null ParcelFileDescriptor for " + pdfUri);
            }
            pdfRenderer = new PdfRenderer(fileDescriptor);
            pageCount = pdfRenderer.getPageCount();
        } catch (Exception e) {
            Log.e(TAG, "Failed to open PDF with PdfRenderer: " + pdfUri, e);
            Toast.makeText(this, R.string.fast_pdf_open_error, Toast.LENGTH_LONG).show();
            // Fallback seamlessly to full LibreOfficeKit viewer/editor
            launchFullLibreOfficeEditor();
            return;
        }

        if (pageCount <= 0) {
            Toast.makeText(this, R.string.fast_pdf_open_error, Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int targetRenderWidth = Math.min(1600, Math.round(dm.widthPixels * 1.4f));

        recyclerView.setAdapter(new PdfPageAdapter(targetRenderWidth));
        updatePageIndicator(0);

        fastScrollSeekBar.setMax(Math.max(0, pageCount - 1));
        fastScrollSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) {
                    updatePageIndicator(progress);
                    layoutManager.scrollToPositionWithOffset(progress, 0);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                userScrubbing = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                userScrubbing = false;
            }
        });

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (userScrubbing)
                    return;
                int firstVisible = layoutManager.findFirstVisibleItemPosition();
                if (firstVisible >= 0 && firstVisible < pageCount) {
                    updatePageIndicator(firstVisible);
                    fastScrollSeekBar.setProgress(firstVisible);
                }
            }
        });
    }

    private void updatePageIndicator(int zeroBasedIndex) {
        pageIndicator.setText(getString(R.string.fast_pdf_page_indicator, zeroBasedIndex + 1, pageCount));
    }

    /** Handoff the current PDF URI to the full LibreOfficeKit editor (LOActivity). */
    private void launchFullLibreOfficeEditor() {
        Intent editIntent = new Intent(Intent.ACTION_EDIT, pdfUri);
        editIntent.setDataAndType(pdfUri, "application/pdf");
        editIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        editIntent.setComponent(new ComponentName(getApplicationContext().getPackageName(), LOActivity.class.getName()));
        startActivity(editIntent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (renderExecutor != null) {
            renderExecutor.shutdownNow();
        }
        if (pageCache != null) {
            pageCache.evictAll();
        }
        try {
            if (pdfRenderer != null) {
                pdfRenderer.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "Error closing PdfRenderer", e);
        }
        try {
            if (fileDescriptor != null) {
                fileDescriptor.close();
            }
        } catch (IOException e) {
            Log.w(TAG, "Error closing file descriptor", e);
        }
    }

    private class PdfPageAdapter extends RecyclerView.Adapter<PdfPageAdapter.PageViewHolder> {

        private final int renderWidth;

        PdfPageAdapter(int renderWidth) {
            this.renderWidth = renderWidth;
        }

        @NonNull
        @Override
        public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pdf_page, parent, false);
            return new PageViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
            holder.boundPageIndex = position;
            holder.pageBadge.setText(String.valueOf(position + 1));

            Bitmap cached = pageCache.get(position);
            if (cached != null && !cached.isRecycled()) {
                holder.pageImage.setImageBitmap(cached);
                return;
            }

            holder.pageImage.setImageBitmap(null);
            final int pageIndex = position;
            renderExecutor.execute(() -> {
                Bitmap rendered = renderPage(pageIndex);
                if (rendered != null) {
                    pageCache.put(pageIndex, rendered);
                    mainHandler.post(() -> {
                        if (holder.boundPageIndex == pageIndex && !isFinishing() && !isDestroyed()) {
                            holder.pageImage.setImageBitmap(rendered);
                        }
                    });
                }
            });
        }

        private Bitmap renderPage(int pageIndex) {
            if (pdfRenderer == null || isFinishing() || isDestroyed())
                return null;
            PdfRenderer.Page page = null;
            try {
                page = pdfRenderer.openPage(pageIndex);
                int pageWidth = page.getWidth();
                int pageHeight = page.getHeight();
                float scale = (float) renderWidth / Math.max(1, pageWidth);
                int bmpWidth = Math.max(1, renderWidth);
                int bmpHeight = Math.max(1, Math.round(pageHeight * scale));

                Bitmap bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bitmap);
                canvas.drawColor(Color.WHITE);
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bitmap;
            } catch (Exception e) {
                Log.e(TAG, "Error rendering PDF page " + pageIndex, e);
                return null;
            } finally {
                if (page != null) {
                    try {
                        page.close();
                    } catch (Exception ignored) {
                    }
                }
            }
        }

        @Override
        public int getItemCount() {
            return pageCount;
        }

        class PageViewHolder extends RecyclerView.ViewHolder {
            final ImageView pageImage;
            final TextView pageBadge;
            int boundPageIndex = -1;

            PageViewHolder(@NonNull View itemView) {
                super(itemView);
                pageImage = itemView.findViewById(R.id.pdf_page_image);
                pageBadge = itemView.findViewById(R.id.pdf_page_badge);
            }
        }
    }
}
