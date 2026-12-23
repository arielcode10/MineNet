package com.example.minenet;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.io.File;
import java.util.List;

public class PostImageAdapter extends RecyclerView.Adapter<PostImageAdapter.ImageViewHolder> {

    private final Context context;
    private final List<String> imageList;
    private final boolean isEditable;
    private OnImageRemoveListener removeListener;

    public interface OnImageRemoveListener {
        void onRemove(int position);
    }

    public PostImageAdapter(Context context, List<String> imageList, boolean isEditable) {
        this.context = context;
        this.imageList = imageList;
        this.isEditable = isEditable;
    }

    public void setOnImageRemoveListener(OnImageRemoveListener listener) {
        this.removeListener = listener;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_post_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        String imagePath = imageList.get(position);
        Object imageModel;
        if (imagePath.startsWith("data:") || imagePath.startsWith("http") || imagePath.startsWith("content:")) {
            imageModel = imagePath;
        } else {
            File imgFile = new File(imagePath);
            imageModel = imgFile.exists() ? imgFile : R.drawable.minenet;
        }

        Glide.with(context)
                .load(imageModel)
                .placeholder(R.drawable.minenet)
                .error(R.drawable.minenet)
                .into(holder.ivThumbnail);

        if (isEditable) {
            holder.btnRemove.setVisibility(View.VISIBLE);
            holder.btnRemove.setOnClickListener(v -> {
                int adapterPos = holder.getBindingAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION && removeListener != null) {
                    removeListener.onRemove(adapterPos);
                }
            });
        } else {
            holder.btnRemove.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return imageList != null ? imageList.size() : 0;
    }

    public static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumbnail;
        ImageView btnRemove;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
            btnRemove = itemView.findViewById(R.id.btnRemoveImage);
        }
    }
}
