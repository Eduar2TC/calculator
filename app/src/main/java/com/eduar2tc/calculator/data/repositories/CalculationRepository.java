package com.eduar2tc.calculator.data.repositories;

import android.content.Context;
import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.eduar2tc.calculator.data.daos.CalculationDao;
import com.eduar2tc.calculator.data.databases.CalculationDatabase;
import com.eduar2tc.calculator.data.entities.CalculationEntity;
import com.eduar2tc.calculator.models.Calculation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

public class CalculationRepository {
    private static final String TAG = "CalculationRepository";
    private static final Executor IO_EXECUTOR = Executors.newSingleThreadExecutor();

    private final CalculationDao calculationDao;

    public CalculationRepository(Context context) {
        CalculationDatabase db = CalculationDatabase.getDatabaseInstance(context);
        calculationDao = db.calculationDao();
    }

    public LiveData<List<Calculation>> getAll() {
        MediatorLiveData<List<Calculation>> mapped = new MediatorLiveData<>();
        mapped.addSource(calculationDao.getAll(), input -> {
            List<Calculation> calculations = new ArrayList<>();
            if (input != null) {
                for (CalculationEntity entity : input) {
                    calculations.add(new Calculation(entity.expression, entity.result, entity.timestamp));
                }
            }
            mapped.setValue(calculations);
        });
        return mapped;
    }

    public void insert(final Calculation calculation) {
        IO_EXECUTOR.execute(() -> {
            try {
                CalculationEntity entity = new CalculationEntity(
                        calculation.getExpression(),
                        calculation.getResult(),
                        calculation.getTimestamp()
                );
                calculationDao.insert(entity);
            } catch (Exception e) {
                Log.e(TAG, "Failed to insert calculation", e);
            }
        });
    }

    public void deleteAll() {
        IO_EXECUTOR.execute(() -> {
            try {
                calculationDao.deleteAll();
            } catch (Exception e) {
                Log.e(TAG, "Failed to clear calculations", e);
            }
        });
    }
}
