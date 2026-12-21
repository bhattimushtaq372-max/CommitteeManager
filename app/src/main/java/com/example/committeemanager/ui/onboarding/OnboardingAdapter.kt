package com.example.committeemanager.ui.onboarding

import com.example.committeemanager.utils.themeColor
import com.example.committeemanager.utils.isDarkTheme

import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.committeemanager.R
import com.example.committeemanager.data.model.OnboardingPage
import com.example.committeemanager.databinding.ItemOnboardingBinding

class OnboardingAdapter(
    private val pages: List<OnboardingPage>,
) : RecyclerView.Adapter<OnboardingAdapter.OnboardingViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        val binding = ItemOnboardingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OnboardingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        holder.bind(pages[position])
    }

    override fun getItemCount(): Int = pages.size

    class OnboardingViewHolder(private val binding: ItemOnboardingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(page: OnboardingPage) {
            val context = binding.root.context
            binding.imgGraphic.setImageResource(page.graphicRes)
            binding.tvSubtitle.text = context.getString(page.subtitleRes)

            val title = context.getString(page.titleRes)
            val highlight = page.highlightedWordRes?.let { context.getString(it) }
            val start = if (highlight.isNullOrEmpty()) -1 else title.lastIndexOf(highlight)

            binding.tvTitle.text = if (start >= 0) {
                SpannableString(title).apply {
                    setSpan(
                        ForegroundColorSpan(context.themeColor(if (context.isDarkTheme) R.attr.accent500 else R.attr.accent700)),
                        start,
                        start + highlight!!.length,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                    )
                }
            } else {
                title
            }
        }
    }
}
