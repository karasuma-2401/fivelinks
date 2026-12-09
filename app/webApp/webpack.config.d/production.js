// Skip heavy production source-map generation so CI and Vercel builds stay fast and within memory limits.
if (config.mode === 'production') {
    config.devtool = false;
}
